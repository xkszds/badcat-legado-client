# R3 Public BookSource Runtime Compatibility Repairs — 2026-12-07

- Task ID: `R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003`
- Branch: `integration/legado-upstream-runtime` only
- Starting branch HEAD: `201b42db30c6d7e310ede3f5622614b67c74efd7`
- Validation evidence baseline: Run #5242 / ID `47703186137`, tested SHA `e8f092e67c5a81c185a9d4e2f295fcd38a9fb93a`
- Pinned Legado behavior baseline: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`
- Parent task: `R3-VALIDATION-COMPREHENSIVE-20261206-001`
- Status: REGISTERED / INVESTIGATION AND REPAIR IN PROGRESS. No compatibility acceptance or APK delivery.

## Goal

Use the exact-HEAD 80-source production-engine campaign to close reproducible normal-use source runtime defects. Preserve Badcat as the product UI and use the pinned Legado behavior as the runtime contract. Do not classify a site response failure as an engine defect without evidence, and do not hide an actual parser/runtime failure as a site failure.

## Evidence from Run #5242

Run #5242 overall GitHub workflow passed on SHA `e8f092e67c5a81c185a9d4e2f295fcd38a9fb93a`, but this is not full Legado compatibility acceptance.

- App JVM reports: 574 tests, 0 failures, 0 errors, 0 skipped.
- Public source Android API35 campaign: 80/80 source descriptors imported through the production catalog; 80/80 real search attempts; 5/80 completed search → detail → TOC → content; 54 explore-category attempts, 11 passed and 43 failed.
- Campaign outcome counts: 44 search failures, 14 empty search results, 11 TOC failures, 6 detail failures, 5 full-chain passes.
- The 43 explore failures are mixed and must not be treated as 43 engine defects. The report includes missing `ruleExplore.bookList` configurations, unsupported AnalyzeUrl WebView options, explicit HTTP/TLS/DNS/site failures, and stage timeouts.
- Confirmed explicit runtime gap: `LegadoUrlResolver.resolve` rejects URL options `webView` / `webJs` as `UNSUPPORTED_RULE`, while `BadcatReadingEngineFactory` already constructs `AndroidSourceWebViewHost` and injects it into `RhinoSourceScriptRuntime`. That WebView service is not wired into the AnalyzeUrl request path.
- Confirmed parser failure signature: several real-source TOC/detail stages return `PARSE` with `Legado CSS evaluation failed: Index: 1, Size: 1`. The failure is wrapped by `LegadoRuleExpressionDispatcher` around `UpstreamLegadoCssRuleEvaluator`; the exact selector and upstream caller must be reproduced before modifying parser behavior.
- 19 stages were recorded as `STAGE_TIMEOUT`, but the campaign harness itself imposes hard 15-second (explore/detail/TOC/content) and 20-second (search) `withTimeout` limits. The normal HTTP transport default is pinned to 60 seconds. The current report does not separate HTTP wait from parser/JS execution; instrument phase timing before attributing these to network or parser. User's priority is to investigate parser execution rather than dismiss these as network timeouts.
- 18 or more `missing bookList rule` diagnostics arise from source descriptors with an empty/missing ExploreRule. Determine pinned upstream behavior and classify these as unconfigured/invalid source rules where appropriate; do not count a missing source rule as a missing runtime API.
- The Python Pinshuzhai endpoint smoke failed at descriptor retrieval because its pinned raw GitHub URL returned HTTP 404. This is a test-fixture/source-reference failure, not a production importer/runtime failure. Its current implementation is an external Python endpoint probe, not in-app Legado E2E.
- API28 and API35 WebView callback probes passed. The API35 public campaign JUnit reported 10/10 tests passed; the network-import instrumentation reported 1/1 passed. The App JVM JUnit report totals 574/574.
- The Debug APK artifact is diagnostic only. Do not deliver it; this task must close compatibility blockers and rerun validation on a new exact HEAD.

## Allowed files

A. AnalyzeUrl WebView execution path (only files directly needed by this defect):
- `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`
- `integration-contract/src/main/kotlin/app/badcat/engine/SourceRuntime.kt`
- `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`
- `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`
- `app/src/main/java/app/badcat/client/runtime/AndroidSourceWebViewHost.kt`
- `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`
- Directly related unit/instrumentation tests for the above files.

B. CSS parser failure:
- `integration-contract/src/main/kotlin/app/badcat/engine/LegadoRuleExpressionDispatcher.kt`
- `integration-contract/src/main/kotlin/app/badcat/engine/CssSearchResultsParser.kt`
- The exact adapter implementation of `UpstreamLegadoCssRuleEvaluator`, only if source review proves the defect is there.
- Directly related CSS/TOC/detail parser tests and public-source instrumentation fixtures.

C. Stage timing and campaign evidence:
- `app/src/androidTest/kotlin/app/badcat/client/runtime/PublicLegadoSourcesEndToEndInstrumentedTest.kt`
- Directly related engine gateway/service instrumentation only if required to distinguish HTTP duration from parser/JS duration.
- `.github/scripts/live-pinshuzhai-reading-smoke.py` and its exact source fixture/reference only to repair the stale external diagnostic probe; never count it as app-runtime E2E.

D. Task evidence:
- This audit file.
- `docs/required/03-LEGADO-VALIDATION-2026-12-06.md`.
- `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.

Do not edit outside this allowlist. If source review proves another caller or file must change, amend this allowlist before touching it.

## Required investigation and implementation sequence

1. Inspect the exact pinned upstream `AnalyzeUrl` / `WebView` / `webJs` behavior, caller order, request headers, cookie synchronization, redirects, cancellation and callback lifecycle. Design a typed host-port handoff; do not expose Android WebView to Rhino or weaken the JS sandbox.
2. Add a fixed contract matrix for `webView` false/true/null/empty, `webJs`, ordinary `js`, `bodyJs`, HTTP method/body/headers/charset, source CookieJar, redirects and cancellation. Implement only semantics proven by pinned upstream.
3. Reproduce each `Index: 1, Size: 1` case using the exact imported source descriptor and sanitized HTTP response fixture. Capture selector, extraction suffix, matched element count, and upstream stack/cause. Differentially compare the pinned upstream CSS evaluator; add minimal regressions before changing production behavior.
4. Instrument the E2E stage so HTTP request time, response decode time, CSS/XPath/JSON parse time, Rhino execution time and orchestration time are separately recorded. Do not let a 15/20-second test-only timeout silently stand in for the pinned production 60-second transport behavior. Preserve bounded script execution and cancellation.
5. Correct campaign accounting for sources whose ExploreRule/bookList is absent: report unconfigured/invalid source rule separately and do not treat it as an engine capability failure. Preserve attempts for all valid configured categories; do not silently drop configured categories.
6. Repair the stale Pinshuzhai external smoke descriptor URL only after validating the exact maintained source file and descriptor identity. Label the result external endpoint-only; in-app E2E must still use the production engine.
7. Run focused contract/unit tests, then the full exact-HEAD GitHub validation workflow. Inspect JUnit, per-source reports, emulator logs, APK/DEX and all failed/continued-on-error steps. Record every source failure by stage and proven cause.

## Safety and exclusions

- No new branch; no main writes, force-push, reset, rebase or history rewrite.
- No changes to original Badcat APK, installed app, original data or signing material.
- No invalid TLS certificate acceptance, certificate pin bypass, HTTPS downgrade, insecure WebView navigation, or cookie cross-source leakage.
- No source-specific hardcoding or test-only production bypass.
- No arbitrary JS execution during import; static preflight and source execution sandbox remain mandatory.
- No false success: a workflow can pass while continue-on-error steps fail; external Python parsing is not app-runtime E2E; import success is not search/reader compatibility.
- No APK delivery until every required compatibility gate passes on the same exact HEAD.

## Acceptance

- AnalyzeUrl WebView/webJs path has pinned-upstream contract coverage and works through typed Android host ports on API28 and API35 without weakening security or lifecycle guarantees.
- Every reproduced CSS failure is either fixed with pinned-upstream differential proof or accurately classified as a source descriptor/site issue with evidence.
- Stage timeout reports distinguish transport, decode, parser and JS execution; no test-only timeout masks the pinned request behavior.
- Campaign has repeatable source corpus hash and stage evidence; configured rule categories are counted accurately; full-chain pass/fail is transparently reported.
- Pinshuzhai external probe is either repaired with a verified maintained descriptor or explicitly disabled as stale diagnostic evidence; it is never described as in-app E2E.
- Full required GitHub validation passes on one exact HEAD and all artifacts are inspected. Only then may the parent release task consider APK delivery.


## Scope amendment — AnalyzeUrl contract refinement (2026-12-07)

Pinned upstream `AnalyzeUrl.kt` at `330e606c4d57e08adc056ff8ab7a4132c784da9a` was inspected directly. Its exact behavior:
- `UrlOption.useWebView()` returns false only for null, empty string, boolean false, or the exact string `"false"`; other present values request WebView.
- `webJs` is passed to BackstageWebView as the page JavaScript when WebView is enabled; a `webJs` field alone does not enable WebView.
- `webViewDelayTime` is clamped to at least zero before dispatch.
- GET/HEAD and other non-POST methods with `webView=true` load the URL in BackstageWebView; POST first performs the HTTP POST and then loads the returned HTML at the response URL unless `followRedirects=false` and the POST response is a redirect.
- In the non-WebView path, `bodyJs` transforms the HTTP response body. The WebView path uses `webJs` and does not apply `bodyJs` in the same branch.
- The host adapter must preserve source headers, source cookie state, User-Agent, redirects, cancellation, delay and HTTP(S)-only navigation. It must not accept invalid TLS certificates or expose Android WebView objects to Rhino.

Additional allowed files for this contract implementation:
- `integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`
- `app/src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt`
- `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlResolverTest.kt`
- `integration-contract/src/test/kotlin/app/badcat/engine/SourceHttpGatewayTest.kt`
- `app/src/test/kotlin/app/badcat/client/runtime/BadcatReadingEngineFactoryTest.kt`
- `app/src/test/kotlin/app/badcat/client/runtime/BadcatSourceHttpGatewayFactoryTest.kt`

No other file is authorized by this amendment. The source campaign's 25 `UNSUPPORTED_RULE` diagnostics were inspected: 18 are missing/empty Explore `bookList` configuration, 5 are AnalyzeUrl `webView/webJs` rejection, one is an invalid chapter URL, and one exceeds the source JavaScript binding size limit. Do not classify all 25 as one runtime defect.


## Run #5245 exact-HEAD validation review — 2026-12-07

- GitHub Actions Run #5245 / ID `47722957967`; exact HEAD `25acb8e4cd041b7838b197e79306543e6bc9f9fe`; branch `integration/legado-upstream-runtime`; fixed Legado SHA unchanged; overall workflow `SUCCESS`.
- All nine jobs completed successfully, including duplicate-run cleanup, Debug assemble/App unit suite, API35 Room/RuleData persistence, chapter identity/ReadConfig, upstream compile/JVM ABI, BookSource import-focused tests, model/lifecycle contracts, SlotMap API28/35 proof, and aggregate validation.
- BookSource import JUnit: 72 tests, 0 failures, 0 errors, 0 skipped.
- The aggregate validation gate emitted `ANDROID_BUILD_VALIDATION=PASS`; all seven required suite summaries were `success`.
- Debug APK was assembled from this exact HEAD; the DEX verifier confirmed 16 DEX files and the pinned `io.legado.app.model.analyzeRule.RuleAnalyzer` class definition. APK SHA-256 reported by the DEX verifier: `12c074b87f6d0af894e28eb959021150981f378b7edefc58f5e72eb3d68c0c59`. The artifact is diagnostic only and must not be delivered while this task's source-compatibility acceptance remains open.
- SlotMap proof result: original API28 verifier failure and API35 private lookup failure reproduced as expected; patched API28 and API35 runtime gates passed; patched D8/minSdk28 proof passed; fork source/concurrency tests passed; acceptance failure list was empty.
- API28 and API35 WebView/RuleAnalyzer instrumentation steps completed successfully; API35 source campaign completed with 10/10 instrumentation tests. The run also uploaded the API28/API35 WebView, RuleAnalyzer, and emulator evidence artifacts.
- Public-source production-engine campaign remains insufficient for broad compatibility: 54 Explore category attempts, 11 passes, 43 failures; only 5 complete search → detail → TOC → content chains. This is a passing *campaign execution* gate, not a broad-source compatibility pass.
- Live diagnostic source sweep: 14 GET descriptors attempted, 9 non-empty HTTP 200 responses. Explicit outcomes include two HTTP 403 responses, one HTTP 444 response, two request timeouts, and parser/rule mismatches on successful HTTP responses. The latter are not to be dismissed as site/network failures without differential parser evidence.
- Additional live checks: Nyasama returned usable search results for 3/5 probes; Bixiange completed GBK POST search → detail → TOC AJAX page → chapter content; Pinshuzhai external Python probe failed before runtime execution because its configured raw GitHub descriptor URL returned HTTP 404. The Pinshuzhai probe remains external endpoint-only evidence, not in-app E2E.
- Source compatibility status remains `IN PROGRESS / NOT ACCEPTED`. The five AnalyzeUrl WebView option failures and CSS `Index: 1, Size: 1` cases remain open for pinned-upstream differential implementation; stage timing still uses the campaign's 15s/20s test wrapper and must distinguish transport/decode/parser/Rhino time. Missing Explore `bookList` rules, invalid chapter URLs, binding-size limits, and external HTTP failures remain separately classified; do not combine them into one runtime defect.
- Next implementation order: (1) trace and implement the typed AnalyzeUrl WebView handoff using the already-existing Android host port, preserving POST/redirect/cookie/header/UA/delay/cancellation semantics; (2) reproduce each CSS exception against exact descriptor/response fixtures and pinned upstream evaluator; (3) add per-phase timings and accurate configured-rule accounting; (4) rerun focused tests and the full exact-HEAD GitHub workflow. No APK delivery until source-runtime acceptance and all required gates pass on the same exact HEAD.


## Scope amendment — Search URL normalization and legacy escape charset (2026-12-07)

- User clarified the active repair target: failures while searching for novels, not source-import behavior.
- Current branch start HEAD: `624af4ce603ddae4cad003ed9c5cd932f1345fe9`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Reproduced corpus evidence: 多多书院（优） has `baseUrl=https://www.txtduo.net/##Rosiapng` but an absolute `searchUrl=https://www.txtduo.net/search.html?searchkey={{key}}`; the old resolver parsed the unrelated base before using the absolute URL. 铁血读书 configures `charset: "escape"`; pinned AnalyzeUrl delegates this to `EncoderUtils.escape`, while host resolver/request validation rejected it despite an existing encoder implementation.
- Allowed files: `WebUrlResolver.kt`, `LegadoUrlResolver.kt`, `SourceRequestFactory.kt`, `LegadoUrlParameterEncoder.kt`; direct tests `WebUrlResolverTest.kt`, `LegadoUrlResolverTest.kt`, `SourceRequestFactoryTest.kt`; this audit and `03-LEGADO-RUNTIME-OVERVIEW.md`.
- Risks: absolute URL bypass must still reject non-HTTP(S) schemes and embedded credentials; relative URLs must still validate base; escape-mode `%uXXXX` must be URI-safe and not double-encoded; UTF-8/GBK and POST body encoding must remain unchanged.
- Acceptance: regression coverage for absolute URL with malformed base, invalid relative base, unsafe schemes/user-info, pinned escape output, no double-encoding, and existing UTF-8/GBK/POST behavior.
- Exclusions: no source-specific special cases; no TLS/certificate/redirect security-policy changes; no importer changes; no live-source campaign, Android instrumentation, APK/DEX, or eight-category acceptance. This commit uses `[skip ci]`; no CI is started. Exact-HEAD Layer-1 validation remains pending user authorization.
- Status: implementation/tests authored; execution and CI verification pending. Historical 80-source counts remain diagnostic baseline only.


## Scope amendment — Pinned Gson URL-option fallback (2026-12-07)

- **Task ID:** `R3-ANALYZEURL-GSON-LEGACY-FALLBACK-20261207-004`
- **Starting exact HEAD:** `fbd705e46d71f296c255744f1bd9444e87321a33`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Confirmed upstream contract:** pinned `AnalyzeUrl.analyzeUrl()` first calls `GSONStrict.fromJsonObject<UrlOption>`; on failure it calls `GSON.fromJsonObject<UrlOption>`. Pinned `GsonExtensions.kt` builds `GSON` from `INITIAL_GSON.newBuilder().create()` and builds `GSONStrict` by setting `Strictness.STRICT`. Host `LegadoUrlResolver.parseOptions()` currently uses strict `JsonParser.parseString` plus a custom single-quote normalizer, but has no equivalent default-Gson fallback.
- **Goal:** reproduce the pinned two-pass syntax acceptance for URL option objects without changing existing field extraction, validation, URL safety, HTTP transport, or script execution behavior.
- **Allowed files:** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlResolverTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Callers/data ownership:** `LegadoUrlResolver.resolve()` is the single URL-option parsing boundary; downstream `LegadoResolvedUrl` consumers and `SourceRequestFactory` retain ownership of request construction/encoding. No changes to importer, source catalog, Rhino, or Android host paths.
- **Risks:** accidentally making all malformed JSON acceptable; diverging from Gson 2.14.0's default legacy strictness; changing current single-quoted source behavior; accepting non-object roots; changing scalar coercion; bypassing absolute HTTP(S), credential, TLS, or request validation.
- **Regression tests:** strict valid JSON remains accepted; a syntax form accepted by pinned default Gson but rejected by strict Gson is accepted by fallback; malformed/truncated input and non-object roots still fail; existing single-quoted POST, backslash escape, method/header/body/timeout/retry, absolute URL, credential rejection and escape charset tests remain unchanged.
- **Validation boundary:** focused contract test source is authored; no test execution, Layer-1 CI, Layer-2 validation, APK, live-source campaign, workflow edit, branch edit, or CI trigger is included without separate authorization. Any future validation must respect the two-layer rule; only Layer 1's four exhaustive items are eligible for Layer-1 execution.
- **Acceptance:** code path demonstrably follows strict-then-default-Gson fallback with pinned Gson 2.14.0 behavior; regressions cover accepted and rejected syntax; exact diff reviewed; status remains NOT VERIFIED until authorized tests run.


### Implementation checkpoint — R3-ANALYZEURL-GSON-LEGACY-FALLBACK-20261207-004

- **Implementation HEAD:** `db82509140d20d045cc6b74b2227ac413d13f215` (exact branch ref verified identical).
- **Changed production behavior:** `LegadoUrlResolver.parseOptions` now attempts a Gson parser configured with `Strictness.STRICT`, then a default `GsonBuilder().create()` parser matching the pinned `GSON` default syntax mode; the pre-existing escape-preserving single-quote normalizer remains only as a final fallback to avoid regressing established host fixtures. URL option field extraction and validation are unchanged.
- **Regression coverage authored:** unquoted option member names accepted by the default Gson fallback; malformed and truncated options rejected; existing single-quoted POST and URL safety/encoding tests retained.
- **Review:** only the registered resolver and direct test files changed for implementation. No importer, catalog, Rhino, HTTP gateway, workflow, or branch changes. URL scheme/user-info checks are unchanged.
- **Validation:** tests were not executed. No Layer-1 CI or Layer-2 validation was triggered. This implementation is **NOT VERIFIED**; do not infer that the historical public-source search failures are resolved until the focused tests and later authorized evidence pass.


### Compatibility correction — malformed URL options follow upstream ignore behavior (2026-12-07)

- **Pinned evidence:** `AnalyzeUrl.analyzeUrl()` at `330e606c4d57e08adc056ff8ab7a4132c784da9a` obtains `urlOption` from strict `GSONStrict.fromJsonObject<UrlOption>`; if null, retries with `GSON.fromJsonObject<UrlOption>`; then applies options only inside `urlOption?.let { ... }`. If both parsers fail, it does not throw or abort URL initialization: the already-resolved `url` continues with default method/headers/body/charset and no parsed options.
- **Correction to previous acceptance text:** malformed/truncated URL-option JSON must NOT be expected to fail the entire URL rule. It must be ignored after both upstream-compatible parser attempts fail, and the base URL request continues with default GET behavior (subject to the normal URL/scheme/credential checks). The previous test named `rejectsMalformedAndTruncatedOptionsAfterBothGsonPasses` asserted the wrong behavior and must be replaced.
- **Implementation target within existing allowlist:** make `parseOptions` nullable; strict Gson first, default Gson fallback second, preserve existing single-quote compatibility fallback, return null if all parsing attempts fail. Do not change URL extraction or URL safety checks.
- **Regression tests:** valid strict JSON parsed; legacy syntax accepted by default Gson parsed; existing single-quoted source fixtures remain accepted; malformed and truncated option objects are ignored while URL resolves as GET with no body/headers; unsafe URL schemes and embedded credentials still fail.
- **Remaining limitation:** the host uses a JsonElement representation for option parsing rather than the upstream typed `UrlOption`; this task only aligns syntax fallback and failure/ignore semantics. Typed field coercion/serialization differences (for example object-valued body/header fields) remain separate audit items and must not be declared fixed here.
- **No Layer 2:** no live-source campaign, APK, Android instrumentation, or eight-category acceptance. No CI/workflow trigger in this correction.


### Implementation checkpoint — malformed option fallback semantics (2026-12-07)

- **Exact code HEAD before documentation closeout:** `065278f4a1d132af3998823d8bb16d66cbd492f4` (branch ref confirmed identical).
- **Production change:** `LegadoUrlResolver.parseOptions` now returns nullable options. It tries strict Gson, then default/legacy Gson, then the existing single-quote compatibility normalizer. If all fail, it returns null so URL resolution continues with default request settings, matching pinned `AnalyzeUrl`'s `urlOption?.let` behavior.
- **Tests authored:** malformed and truncated option objects resolve the URL with GET/no body/no custom headers; legacy unquoted names use default-Gson fallback; existing single-quoted POST remains covered; malformed options do not bypass HTTP(S)/credential validation.
- **Exact changed paths:** `LegadoUrlResolver.kt`, `LegadoUrlResolverTest.kt`, this audit, and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No other runtime, import, Rhino, transport, workflow, or branch files changed.
- **Verification status:** source diff reviewed against pinned `AnalyzeUrl.kt` and `GsonExtensions.kt`; tests have not been executed. No Layer-1 CI was triggered; no Layer-2 activity. Status remains **IMPLEMENTED / NOT VERIFIED**.
- **Open compatibility gap:** option parsing still uses a host `JsonObject` projection instead of upstream typed `AnalyzeUrl.UrlOption`. This can differ for Any?-typed body/headers, String/number coercion, aliases such as `resolveIp`, and option-specific setter normalization. Do not mark URL-option compatibility complete based on this task.


### Real-source reproduction — 独步小说（优） search URL (2026-12-07)

- Retrieved the exact public corpus used by run #5242 from `app/src/androidTest/assets/legado-sources/public-source-campaign-20261206.json`; corpus SHA-256 recorded in report: `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`; descriptor SHA-256 for this source: `8b852713ece933472b67daac9d4503fdea7f96babdc9ac1d7eb9d41cbb132790`.
- Exact descriptor: source `独步小说（优）`, host `www.dbxsn.com`, search URL `/plus/search.php?q={{key}}, {"body": "id"="search-form"}`.
- Run #5242 report classified its search stage as `INVALID_SOURCE` with `MalformedJsonException: Unterminated object at line 1 column 15 path $.body`.
- Pinned upstream behavior proves that when both typed Gson attempts fail, `urlOption` remains null and AnalyzeUrl continues with the interpolated URL and default GET behavior. This is therefore a host-side error-semantics mismatch, not evidence that the website rejected the request.
- Added a focused resolver regression reproducing the exact malformed option expression after key interpolation, asserting the URL remains `https://www.dbxsn.com/plus/search.php?q=cat`, method GET, and null body. This is a deterministic parser contract test; it does not claim that the live site returns search results.


- **Final source/test snapshot after exact-source regression:** test update commit `1bb4776307c00ea0d6c124c55c5de326e8b7e111`; latest audited branch HEAD before this note `8721cd09f9a7ef2fb0913c56b1bfbacceda3add1`. Branch was confirmed identical to that SHA. The only production source change remains the nullable fallback in `LegadoUrlResolver.kt`; the exact `dbxsn.com` regression is test-only. All tests remain unexecuted.


## Scope registration — typed AnalyzeUrl option semantics and scoped dnsIp (2026-12-07)

- **Task ID:** `R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005`
- **Starting exact HEAD:** `8b60a8cf766ebdf172f71b7ede28c3548953f9a1`; active branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **User-visible target:** novel search failures caused by URL option parsing/transport mismatches. No source-import work and no broad live-source campaign in this task.
- **Pinned upstream evidence:** `AnalyzeUrl.UrlOption` uses typed fields (`Int?`, `Long?`, `String?`, `Any?`), `@SerializedName(dnsIp, alternate=[resolveIp])`, and getter semantics for body, headers, timeout, redirect, WebView and DNS. `AnalyzeUrlNetworkOptions.kt` defines exact timeout coercion/range, Boolean coercion, literal-only IPv4/IPv6 parsing, host-scoped DNS, and proxy/DNS incompatibility. `GsonExtensions.kt` defines the pinned GSON adapters: `LONG_OR_DOUBLE`, Map<String,Any> integer-preserving deserialization, StringJsonDeserializer, IntJsonDeserializer, and strict/default Gson pair.
- **Confirmed host gaps:** `LegadoUrlResolver` currently projects a `JsonObject` and hand-coerces option fields; it rejects both `dnsIp` and `resolveIp`. `SourceHttpRequest` has no DNS override field. `OkHttpSourceRequestClient.clientFor` applies timeout/redirect but not scoped DNS. This makes valid pinned DNS-option sources fail before transport, and typed coercion may diverge for headers/body/timeout/retry.
- **Callers and data flow audited:** `LegadoUrlResolver.resolve` → `LegadoResolvedUrl` → `SourceRequestFactory.create` → `SourceHttpRequest` → `OkHttpSourceRequestClient.execute/clientFor`; `SourceHttpGateway.execute` is the production search/detail/TOC/content gateway. Direct tests exist for resolver, request factory, gateway and OkHttp client. App host factory injects the same gateway and does not need a new public API for this scope.
- **Allowed files:** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceRuntime.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceRequestFactory.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`; direct tests `LegadoUrlResolverTest.kt`, `SourceRequestFactoryTest.kt`, `SourceHttpGatewayTest.kt`, `OkHttpSourceRequestClientTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Implementation requirements:** replace the raw JsonObject field projection with a private typed URL-option model whose field types/aliases and parsing use pinned Gson-compatible adapters; strict Gson first, default Gson second, and if both fail ignore the entire option object as already corrected. Preserve the historical single-quoted source compatibility only as a final fallback. Apply upstream getter semantics: headers map values become strings; object/array body is serialized with pinned Gson numeric behavior; timeout accepts only upstream-supported numeric/string forms and valid range; followRedirects uses pinned Boolean parser; retry preserves upstream integer parsing while enforcing existing transport safety bounds; webView and delay follow pinned semantics. Add `dnsIp`/`resolveIp` to the typed request and apply validated literal addresses only to the resolved request host using a scoped OkHttp DNS resolver; unrelated hosts must use fallback DNS. Invalid DNS literals fail closed. Keep TLS validation, HTTPS downgrade prevention, URL credential rejection, cookie isolation and cancellation unchanged. Do not implement `type`, remote `serverID`, or unrelated proxy behavior in this task; keep unsupported semantics explicit and document them.
- **Regression risks:** JSON parse failure must ignore the whole option object, not partially apply fields; typed Gson number/string coercion and Any? serialization must match pinned adapters; alias precedence must match Gson; DNS override must never affect other hosts, must reject hostnames/CIDRs/zone identifiers, and must not weaken certificate verification; no DNS override may leak between sources/requests; timeout/redirect/cookie behavior must remain unchanged.
- **Required tests:** strict and default Gson typed option parsing; malformed JSON ignores all options; numeric/string timeout edge values; Any? body serialization and header scalar conversion; retry invalid/overflow behavior; dnsIp and resolveIp aliases; IPv4/IPv6 literals, comma-separated values, malformed literals, host scoping and fallback DNS for other hosts; source request propagation; regression for timeout/redirect/retry/charset/cookie/TLS safety.
- **Validation boundary:** first-layer items only when authorized: self-written contract/feature tests, fixed Rhino dependency validation, restricted Rhino host tests, and third-category App unit tests. No APK, instrumentation, API matrix, WebView E2E, live-source campaign, or eight-category acceptance. No CI/workflow trigger is included in this registration.
- **Exit criteria:** typed options and DNS handoff are source-reviewed against pinned upstream helpers; focused tests authored and run when execution is available; all affected caller paths reviewed; exact diff and branch ref verified; remaining unsupported options reported without claiming full AnalyzeUrl parity.


### Implementation checkpoint — R3-ANALYZEURL-TYPED-OPTIONS-DNS-20261207-005

- **Exact implementation/test HEAD:** `416c44c01aa5ed810df44b2d823796c154c00eeb`; active branch ref compared identical. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Typed URL-option parsing implemented:** `LegadoUrlResolver` now deserializes a private typed `PinnedUrlOption` through pinned-compatible Gson settings: `LONG_OR_DOUBLE`, String/Int deserializers, strict pass then default pass, with the existing single-quote compatibility fallback last. If both pinned passes and the compatibility pass fail, the entire option object is ignored and URL resolution continues with defaults.
- **Option semantics implemented:** method maps POST/HEAD explicitly and all other values to GET as pinned AnalyzeUrl does; headers accept Any?-typed map or JSON-string map; object/array body serializes with Gson while strings pass through; timeout and followRedirects use the pinned parsers; retry uses numeric-only Int semantics; webView, delay, charset, webJs/bodyJs/js are retained; `dnsIp` and `resolveIp` alias are accepted and trimmed. The pinned custom MapDeserializerDoubleAsIntFix is ported for the string-valued headers map path; Any?-typed object headers retain ObjectTypeAdapter number semantics.
- **DNS transport implemented:** `dnsIp` is carried through `LegadoResolvedUrl` → `SourceRequestFactory` → `SourceHttpRequest` → `OkHttpSourceRequestClient`. Only literal IPv4/IPv6 values are accepted; the request's resolved host uses the override and all other hosts delegate to the base DNS resolver. No TLS certificate, hostname verification, redirect downgrade, or cookie policy was relaxed.
- **Timeout parity correction:** URL timeout now modifies read timeout and uses pinned `derivedCallTimeoutMillis` (minimum 60 seconds, doubled read timeout, capped at Int.MAX_VALUE); it no longer overwrites shared connect/write timeouts. Direct client tests were updated accordingly.
- **Regression tests authored:** strict/default/legacy option parsing and malformed-ignore regressions retained; method fallback matrix; typed header/body/timeout/retry coercion; header JSON-string vs object number behavior; timeout boundaries; dnsIp/resolveIp alias and trimming; request-factory and gateway propagation; literal validation, host-scoped DNS fallback, request-specific DNS application and invalid-value failure; timeout derivation. Existing URL safety, charset, cookie, retry and redirect tests remain in the touched test classes.
- **Changed paths:** `LegadoUrlResolver.kt`, `SourceRuntime.kt`, `SourceRequestFactory.kt`, `OkHttpSourceRequestClient.kt`; tests `LegadoUrlResolverTest.kt`, `SourceRequestFactoryTest.kt`, `SourceHttpGatewayTest.kt`, `OkHttpSourceRequestClientTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Known exclusions/remaining gaps:** URL option `type` and `serverID` remain explicit fail-closed unsupported cases per registered scope; proxy + dnsIp compatibility is not integrated because the current request contract has no upstream proxy port; `origin` is not consumed by this request path. Existing host redirect policy continues to block HTTPS→HTTP downgrade even when followRedirects is true; this security constraint is intentionally not weakened. This is not complete AnalyzeUrl parity.
- **Validation:** source-level review against pinned `AnalyzeUrl.kt`, `AnalyzeUrlNetworkOptions.kt`, and `GsonExtensions.kt`; tests are authored but **not executed**. No CI/workflow was triggered, no active CI was cancelled, no server build, APK, Layer 2 or live-source campaign was run. Status: **IMPLEMENTED / NOT VERIFIED**. All results are attached only to exact HEAD `416c44c01aa5ed810df44b2d823796c154c00eeb`.


## Scope registration — AnalyzeUrl BackstageWebView handoff parity (2026-12-07)

- **Task ID:** `R3-ANALYZEURL-WEBVIEW-HANDOFF-20261207-006`
- **Starting exact HEAD:** `1831cc8cba33fb00311d5c378dd62be1776728ad`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Target:** historical #5242 search-stage failures that require `webView=true`; audit and align the current gateway-to-Android BackstageWebView handoff without replacing the existing Android host or weakening its TLS checks.
- **Pinned upstream evidence:** `AnalyzeUrl.getStrResponseAwait()` calls `BackstageWebView(url, html, tag, javaScript = webJs ?: jsStr, sourceRegex, headerMap, delayTime)`. Its BackstageWebView applies a default 60,000ms timeout; URL option `timeout` configures the OkHttp read/call timeout, not the GET WebView lifecycle timeout. POST with WebView first performs the configured HTTP POST, honors `shouldReturnRedirectBeforeWebView`, then renders response HTML at the final URL. `WebViewRequestConfig.kt` moves User-Agent to WebSettings and removes CookieJar/proxy internal options from additional headers. BackstageWebView defaults delay to 900ms only when JS is null and configured delay is zero.
- **Confirmed host gap:** `SourceHttpGateway` currently forwards `resolved.webJs` only, has no equivalents for the upstream `jsStr` and `sourceRegex` arguments, and applies `resolved.timeoutMillis` to the WebView timeout. `LegadoUrlResolver` also converts blank `webJs` to null, which changes the upstream Elvis precedence. The Android `SourceWebViewRequest` already has `sourceRegex`; the gateway factory currently does not forward it.
- **Call/data flow:** `SourceHttpGateway.execute` → `LegadoWebViewRequest` → `BadcatSourceHttpGatewayFactory.sourceWebViewExecutor` → existing `SourceWebViewRequest` → `AndroidSourceWebViewHost.execute`. The Android host already implements capture-regex matching, delay, cookies, JS result polling, cancellation and request-owned WebView cleanup; no Android WebView lifecycle rewrite is registered.
- **Allowed files:** `integration-contract/src/main/kotlin/app/badcat/engine/LegadoUrlResolver.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceRuntime.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceHttpGateway.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`; direct tests `LegadoUrlResolverTest.kt`, `SourceHttpGatewayTest.kt`, and new `app/src/test/kotlin/app/badcat/client/runtime/BadcatReadingEngineFactoryTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Implementation requirements:** preserve blank `webJs` distinctly from null; choose `webJs ?: jsStr` exactly; carry optional `sourceRegex` through the typed gateway request into existing Android `SourceWebViewRequest`; keep GET WebView timeout at upstream default 60,000ms irrespective of URL-option HTTP timeout; for POST preserve URL-option timeout on the HTTP POST while WebView phase remains 60,000ms; retain final response URL/HTML, delay, headers, cookie synchronization and followRedirects=false 3xx short-circuit. Keep TLS certificate validation strict and keep HTTPS downgrade blocked.
- **Risks:** changing blank-vs-null JS precedence; accidentally dropping the POST request timeout while fixing WebView timeout; applying WebView timeout to the wrong phase; not forwarding sourceRegex; altering request headers/cookie/UA; losing final URL on POST; accidentally making redirect policy weaker; changing cancellation or WebView resource ownership.
- **Required tests:** blank vs absent webJs; webJs overrides jsStr and absent webJs falls back to jsStr; sourceRegex reaches host request; GET with URL timeout still uses 60s WebView timeout; POST uses configured timeout for HTTP request and 60s for WebView phase; POST redirect with followRedirects=false returns response without WebView; existing cookie/header/final-URL/JS/delay behavior remains covered; app factory forwards sourceRegex.
- **Validation boundary:** author focused contract/App unit tests only; no test execution or CI trigger is authorized by this registration. If later authorized, Layer 1 remains limited to the four user-defined items. No Android WebView instrumentation, APK, live-source campaign, API matrix, or Layer 2.
- **Exit criteria:** pinned call semantics and gateway/factory propagation reviewed; focused tests authored; exact diff and branch ref checked; no TLS relaxation; report implementation and verification separately.


### Implementation checkpoint — R3-ANALYZEURL-WEBVIEW-HANDOFF-20261207-006

- **Exact implementation/test HEAD:** `2128c495102feec04b39d11682bf6ec2466f022c`; branch ref compared identical before documentation closeout. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Pinned WebView handoff aligned:** `LegadoUrlResolver` preserves blank `webJs` instead of collapsing it to null. `SourceHttpGateway.execute` now accepts the upstream `jsStr` fallback and `sourceRegex` arguments, chooses `resolved.webJs ?: webViewJavaScript`, and carries sourceRegex into `LegadoWebViewRequest` and the existing Android `SourceWebViewRequest` host contract.
- **Timeout phases separated:** GET WebView uses BackstageWebView's pinned default 60,000ms lifecycle timeout regardless of URL-option timeout. For POST+WebView, the HTTP POST still receives the URL-option timeout through `SourceHttpRequest`; after successful POST, the WebView HTML-rendering phase uses 60,000ms. `followRedirects=false` still returns a 3xx POST response before WebView, preserving existing behavior.
- **Android mapping:** extracted a pure `createSourceWebViewRequest` projection in `BadcatReadingEngineFactory.kt`; it forwards sourceRegex, headers, UA, cookie snapshot, JS, delay and timeout. The existing Android WebView host remains unchanged and continues to enforce strict TLS certificate validation, HTTP(S)-only navigation, cancellation and request-owned cleanup.
- **Regression tests authored:** GET option timeout vs WebView timeout; POST option timeout vs WebView timeout; webJs-over-jsStr precedence; absent webJs fallback; blank webJs precedence; sourceRegex forwarding through gateway and Android host projection. Existing POST final-URL/HTML and followRedirects=false redirect tests remain.
- **Changed paths:** `LegadoUrlResolver.kt`, `SourceRuntime.kt`, `SourceHttpGateway.kt`, `BadcatReadingEngineFactory.kt`; tests `SourceHttpGatewayTest.kt`, `BadcatReadingEngineFactoryTest.kt`; this audit and `03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Known intentional security divergence:** pinned upstream BackstageWebView calls `SslErrorHandler.proceed()` for active WebView requests. Badcat continues to cancel invalid WebView certificates; this is intentionally not changed because TLS validation must not be bypassed. Host WebView is request-owned rather than pooled; no lifecycle rewrite was attempted in this task.
- **Validation:** implementation reviewed against pinned `AnalyzeUrl.kt`, `BackstageWebView.kt` and `WebViewRequestConfig.kt`. Tests are authored but **not executed**. No CI/workflow was triggered or cancelled; no APK, Android instrumentation, live-source campaign or Layer 2 was run. Status **IMPLEMENTED / NOT VERIFIED**, exact code/test evidence applies only to `2128c495102feec04b39d11682bf6ec2466f022c`.


## Scope registration — safe HTTP→HTTPS redirect upgrades (2026-12-07)

- **Task ID:** `R3-SAFE-HTTP-HTTPS-REDIRECT-20261207-007`
- **Starting exact HEAD:** `6bb6c976f718a7d4a9a5f2dfaa9659bdad785456`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Historical evidence:** public-source campaign #5242 returned HTTP 301 for `古龙武侠（优+）` (`m.gulongbbs.com`), `爱久久网（优+）` (`www.jjjxsw.com`), and `双语小说（英）` (`www.shubang.net`). All three corpus search URLs begin with HTTP. Their 301 responses occurred quickly (42–1,065ms), so this is not the 20-second stage timeout category.
- **Confirmed transport cause:** `OkHttpSourceRequestClient` sets `followSslRedirects(false)` on the shared client and again on per-request clients. OkHttp therefore refuses protocol-changing redirects, including safe HTTP→HTTPS upgrades. Existing `SafeRedirectInterceptor` already validates every redirect target as credential-free HTTP(S) and explicitly rejects HTTPS→HTTP downgrade.
- **Pinned upstream comparison:** the pinned default OkHttp client follows SSL/protocol redirects by default; `AnalyzeUrlNetworkOptions.buildRequestClient` preserves upstream redirect behavior when the source option is enabled. The host's custom redirect guard provides the required no-downgrade safety boundary.
- **Allowed files:** `integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/OkHttpSourceRequestClientTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Implementation requirements:** allow OkHttp to follow safe protocol upgrades; keep `SafeRedirectInterceptor` active for all redirects; preserve HTTP(S)-only schemes, credential rejection, host redirect following behavior, cookie merge/isolation, per-request timeout and cancellation. Do not relax certificate chain or hostname validation. Do not enable HTTPS→HTTP downgrade.
- **Required tests:** direct target-policy tests for HTTP→HTTPS allowed, HTTPS→HTTP rejected, credential-bearing target rejected, non-HTTP schemes rejected; client configuration confirms protocol redirects enabled; ensure per-request `followRedirects=false` still disables redirects; existing URL/credential/TLS/cookie/redirect tests remain. If no HTTPS test fixture with a trusted local certificate exists, do not invent a trust-all test; clearly mark end-to-end upgrade unverified.
- **Validation boundary:** tests may be authored only; no test execution or CI trigger is included. No live-site requests, server, APK, Android instrumentation or Layer 2.
- **Exit criteria:** actual OkHttp setting and custom guard reviewed together; no TLS bypass; tests authored; exact diff/branch ref verified; report implementation separately from runtime verification.


### Scope correction — upstream per-request redirect option semantics (2026-12-08)

- Re-audit of the current branch found the initial safe-upgrade change is already present in `OkHttpSourceRequestClient`: the shared client has `followRedirects(true)` and `followSslRedirects(true)`, and the safe redirect interceptor rejects HTTPS→HTTP, credential-bearing and non-HTTP(S) targets.
- However, the current per-request projection applies only `followRedirects(value)`. Its regression test explicitly expects `followSslRedirects` to remain true when `followRedirects=false`. This differs from pinned `AnalyzeUrlNetworkOptions.buildRequestClient`, which applies both `followRedirects(it)` and `followSslRedirects(it)` from the same option.
- Corrected acceptance: default/null option permits both redirect classes subject to the host's safe-target guard; explicit true enables both; explicit false disables both. SafeRedirectInterceptor remains installed in every client. HTTPS→HTTP remains blocked when redirects are enabled; invalid certificate/hostname verification is unchanged.
- The already-present HTTP→HTTPS enablement and associated tests are part of this task's in-progress branch diff; this task now closes the remaining false-option parity mismatch. No other files are added to the allowlist.
- Tests must assert default=true/true, explicit true=true/true, explicit false=false/false, and that the safety interceptor remains present for all variants. No trust-all TLS fixture, live-source run, CI trigger or Layer 2.


### Implementation checkpoint — R3-SAFE-HTTP-HTTPS-REDIRECT-20261207-007

- **Exact code/test HEAD:** `ac7813d045b9a11a7a035fc09a7df87490d55cff`; branch `integration/legado-upstream-runtime` was compared with this SHA and returned identical. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Default redirect capability:** shared OkHttp client uses `followRedirects(true)` and `followSslRedirects(true)`, enabling HTTP→HTTPS upgrades by default. `SafeRedirectInterceptor` remains installed and rejects HTTPS→HTTP, credentials and non-HTTP(S) targets.
- **Per-source option parity:** explicit `followRedirects=true` now sets both OkHttp flags true; explicit false sets both false; null leaves the default true/true behavior. This matches pinned `AnalyzeUrlNetworkOptions.buildRequestClient` and closes the remaining per-request semantic gap.
- **Regression test:** direct client configuration asserts default true/true, explicit true/true, explicit false/false, and preservation of SafeRedirectInterceptor in all cases. Existing redirect target tests continue to cover HTTP→HTTPS allow, HTTPS→HTTP reject, credentials and unsafe schemes.
- **Changed paths across this task's exact diff from starting HEAD:** only `OkHttpSourceRequestClient.kt`, `OkHttpSourceRequestClientTest.kt`, this audit and `03-LEGADO-RUNTIME-OVERVIEW.md`. No other callers of `followSslRedirects` were found in project search.
- **Validation:** reviewed against pinned `AnalyzeUrlNetworkOptions.kt`; tests are authored but **not executed**. No push CI runs or commit status checks exist for this SHA; no workflow was triggered/cancelled. No live-site HTTP request, trusted-certificate redirect E2E, APK, instrumentation or Layer 2 was run. Certificate chain and hostname verification remain unchanged. Status **IMPLEMENTED / NOT VERIFIED**.


## Scope registration — historical dash searchUrl source regression triage (2026-12-08)

- **Task ID:** `R3-DASH-SEARCHURL-DAOMUBIJI-20261208-008`
- **Starting exact HEAD:** `0a03bacc11e56e4b59bee11e8932a5a51171d030`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** public-source campaign #5242, source `盗墓笔记（优+）`, descriptor SHA-256 `8f36b8f519d1ff726bf3688c6e5dd7c2b6ffad12b116e5e1efbb548e65d6f72a`, base `http://www.daomubiji.com`, searchUrl `-`. Historical search failed locally in 23ms with `Resolved URL must be an absolute HTTP(S) URL without embedded credentials`.
- **Pinned upstream semantics:** `NetworkUtils.getAbsoluteURL(baseURL, relativePath)` uses Java `URL(baseURL, relativePath)` for a valid base URL. For this descriptor, `-` resolves to `http://www.daomubiji.com/-`. Current host path is `LegadoBookSourceCodec.toEngineSource` (baseUrl=sourceId) → `BookSourceSearchUrlResolver` (returns searchUrl unchanged) → `SourceSearchService` → `SourceHttpGateway` → `LegadoUrlResolver` → `WebUrlResolver`.
- **Current source-level observation:** the current codec maps `baseUrl=sourceId`; `WebUrlResolver` resolves relative paths using `URI.resolve`; source inspection and Java URI/URL semantics both predict an absolute credential-free URL for this descriptor. Therefore the old diagnostic is not yet reproduced and its historical root cause is unconfirmed; do not weaken URL security or special-case this source.
- **Allowed files:** direct contract regression `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlResolverTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No production edit unless a reproducible current failure is demonstrated and the allowlist is amended first.
- **Required tests:** exact `LegadoUrlResolver.resolve("http://www.daomubiji.com", "-")` yields `http://www.daomubiji.com/-`; add a second assertion that the relative reference remains credential-free HTTP(S). Keep existing rejection tests for credential-bearing URLs, unsafe schemes and malformed bases.
- **Validation boundary:** test authoring/source review only; no test execution or CI trigger in this task. No live-source call, APK, instrumentation, Layer 2 or broad public-source campaign.
- **Exit criteria:** exact descriptor and pinned URL-join behavior represented by regression; determine whether current resolver is already correct or identify a concrete reproducer before any production change; record exact SHA and unverified status honestly.


### Triage checkpoint — R3-DASH-SEARCHURL-DAOMUBIJI-20261208-008

- **Exact code/test HEAD:** `1a1a72813d178a612dbb047fa4b0d6414c1f8635`; branch ref compared identical. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Added `resolvesHistoricalDashSearchUrlAgainstValidSourceBaseLikePinnedNetworkUtils` to `LegadoUrlResolverTest.kt`. It uses the exact historical source base and `searchUrl="-"`, asserting `http://www.daomubiji.com/-`, GET semantics and no URL user-info.
- Current source review shows the codec supplies `baseUrl=sourceId`, the search resolver returns the descriptor URL unchanged, and the URI resolver uses the same relative-reference resolution result as pinned Java URL joining. No current production mismatch was demonstrated; **no production file was changed**. The 2026-12-06 failure's exact historical runtime inputs/stack are unavailable in the report, so its original cause remains unconfirmed.
- **Changed paths:** only the direct resolver test, this audit and the runtime overview.
- **Validation:** regression authored but **not executed**; no CI run/workflow triggered; no live request or Layer 2. Status **TRIAGED / NOT VERIFIED**. Do not call the historical source fixed or the failure reproduced.


## Scope registration — restore upstream-compatible search request deadline (2026-12-08)

- **Task ID:** `R3-SEARCH-REQUEST-DEADLINE-20261208-009`
- **Starting exact HEAD:** `49061f5dcd168e6f95546d27faace83ba2e82c95`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Observed app-side defect:** `SourceSearchActivity` wraps every per-source search/explore call in a hard `withTimeout(15_000)`. Cancellation propagates to `OkHttpSourceRequestClient.awaitResponse`, which cancels the underlying OkHttp call. Thus the UI aborts sources after 15s even though the host HTTP client permits a 60s call and pinned upstream `HttpHelper.kt` defaults to connect 15s, write 15s, read 60s, call 60s. The public-source campaign #5242 harness separately cut off stages at 20s; ten source failures were classified as exceeding that harness limit, so the app's 15s deadline is a stricter independent limit.
- **Pinned upstream evidence:** `HttpHelper.kt` at SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a` configures `readTimeout(60s)` and `callTimeout(60s)`. `AnalyzeUrlNetworkOptions.buildRequestClient` retains a minimum derived whole-call timeout of 60s when a URL timeout is supplied. The UI wrapper must not cancel a normal source request before this transport deadline.
- **Allowed files:** `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`; expose the per-source deadline as an internal constant in that file for direct testability; new `app/src/test/kotlin/app/badcat/client/SourceSearchTimeoutPolicyTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Implementation requirements:** set the per-source outer search/explore deadline to 60,000ms, matching pinned default call timeout; keep the existing semaphore, parallelism, cancellation handling, partial result collection, UI layout and error presentation unchanged. Do not use source `respondTime` as a timeout (it is response-time metadata/sorting, not the pinned request deadline). Do not add unbounded/no-timeout requests.
- **Regression risks:** accidentally leave the private 15s constant in place; change concurrency or cancellation behavior; make source requests unbounded; alter UI behavior beyond the timeout; conflate source-specific URL-option timeout with the outer UI cap. Keep request-specific HTTP timeout behavior in `OkHttpSourceRequestClient` unchanged.
- **Required tests:** app unit test asserts the exposed search deadline is exactly 60,000ms and documents the pinned default; retain compile coverage for the activity's timeout call and existing app unit suite. No broad acceptance.
- **Validation boundary:** only Layer 1 is relevant; author the Third-category App unit test. No workflow/CI trigger, APK, instrumentation, API matrix, live-source campaign, server or Layer 2.
- **Exit criteria:** 15s host-only cutoff removed; 60s cap explicit/tested; diff limited to allowlist; exact branch HEAD and no-CI status recorded. Status must remain unverified until the relevant App unit tests are actually run.


### Implementation checkpoint — R3-SEARCH-REQUEST-DEADLINE-20261208-009

- **Exact code/test HEAD:** `9129268baa272e05ec67649d3c07d82b0b49b985`; branch ref compared identical. Pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Changed `SourceSearchActivity`'s per-source outer `withTimeout` from 15,000ms to 60,000ms. Exposed the constant as internal for a direct app unit test. Existing semaphore (six parallel requests), coroutine cancellation propagation, result aggregation and UI/error copy are unchanged.
- Added `SourceSearchTimeoutPolicyTest.perSourceSearchDeadlineMatchesPinnedLegadoHttpCallTimeout`, asserting the 60,000ms deadline. Search confirms the activity is the only production reference to this constant and no 15s search deadline remains.
- **Changed paths:** `SourceSearchActivity.kt`, new `SourceSearchTimeoutPolicyTest.kt`, this audit and runtime overview.
- **Pinned basis:** `HttpHelper.kt` defaults to 60s read and 60s call timeout; URL-option-derived call timeout has a 60s minimum. The UI's old 15s wrapper could cancel a normal in-flight source request before the upstream-compatible transport deadline.
- **Validation:** test authored but **not executed**. No push CI run or status check exists for this SHA; no workflow triggered/cancelled. No live-source campaign, APK, instrumentation or Layer 2. Status **IMPLEMENTED / NOT VERIFIED**.


## Scope registration — decompose historical search-stage timeout sources (2026-12-08)

- **Task ID:** `R3-SEARCH-TIMEOUT-DECOMPOSITION-20261208-010`
- **Starting exact HEAD:** `c1ef78f4b64e09b747abbb11e0e37548f87a535c`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Question:** determine which independent deadlines can terminate novel search: UI outer deadline, per-stage campaign harness deadline, per-evaluation Rhino deadline, transport call timeout, and cumulative parser/field work.
- **Source facts:** UI search/explore outer deadline is now 60s (task #009); campaign `runStage("search")` imposes 20s; production `RhinoSourceScriptRuntime` defaults to 15s per evaluate and permits at most 30s; search parser processes candidate rows and fields sequentially, invoking Rhino for each applicable `@js` rule. Runtime timeout maps to `RULE_TIMEOUT`; campaign's own 20s timeout maps to `source_rule_or_parser_timeout`.
- **Evidence limitation:** historical #5242 records only a stage-level failure category and elapsed total, not phase timings or per-script timings. It cannot distinguish slow HTTP, a single Rhino evaluation timeout, repeated field evaluations, or cumulative parser work. No source-specific root cause is proven.
- **Allowed paths for this triage checkpoint:** this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No production code, instrumentation campaign, workflow, CI, APK, live-source test, or Layer 2 changes.
- **Safety/compatibility guard:** do not raise the Rhino 30s hard maximum, remove instruction observation, disable cancellation, or broaden host access to hide timeouts. Do not treat the 60s UI change as proof that the historical ten failures are fixed.
- **Next evidence needed:** per-stage breakdown separating transport elapsed time, rule/selector work, each Rhino evaluation duration/count, and parser total. Gathering it through the live public-source campaign is Layer 2 and requires separate explicit authorization; this registration does not authorize it.
- **Status:** STATIC TRIAGE ONLY / NOT VERIFIED.


### Triage checkpoint — R3-SEARCH-TIMEOUT-DECOMPOSITION-20261208-010

- Static inspection at starting HEAD `c1ef78f4b64e09b747abbb11e0e37548f87a535c` confirms four distinct timing layers: app UI per-source search/explore deadline 60s (task #009); public-source campaign search-stage deadline 20s; production Rhino per-evaluation default 15s / hard maximum 30s; pinned HTTP transport default call timeout 60s.
- `RhinoSourceScriptRuntime.evaluate` wraps initialization and script execution in its own timeout. A timeout is returned as `EngineErrorCode.RULE_TIMEOUT`. `CssSearchResultsParser.parseWithScripts` processes candidate cards and their configured fields sequentially; JS-backed bookList and field suffixes/template rules can each invoke the runtime. Therefore cumulative parser work can exceed the campaign's 20s even when individual script evaluations do not reach their 15s limit.
- The campaign's `runStage` independently wraps the entire search operation in 20s and records only total stage duration plus a generic timeout category. The historical #5242 JSON does not contain per-request, per-rule, per-field or per-script timing, so it cannot establish whether the ten historical failures were slow network calls, single-script timeouts, or cumulative parsing.
- No production change is justified from the available evidence. In particular, do not raise the Rhino hard maximum, bypass instruction observation, or weaken cancellation/security. The 60s UI fix only removes the old 15s app-side cap; it does not establish that the ten failures are resolved.
- **Changed paths:** this audit and runtime overview only. **No code/test changes; no tests executed; no CI triggered/cancelled; no workflow, APK, live-source campaign or Layer 2 activity.** Status **STATIC TRIAGE ONLY / NOT VERIFIED**.


## Scope registration — real public-source search phase telemetry (2026-12-08)

- **Task ID:** `R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011`
- **Starting exact HEAD:** `fdfb5a7ba5f2ab05db48ed2b6afbb0c873038c83`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Authorization:** user explicitly authorized obtaining real public-source runtime data in this conversation. This authorizes the narrow search-only real-source diagnostic scope below, not the eight-category complete acceptance.
- **Question:** attribute the ten historical #5242 search-stage timeout sources to request/transport time, parser/rule time, Rhino evaluation time, or the overall stage deadline, using fresh runtime observations rather than the old aggregate timeout label.
- **Target cohort:** 有度轻说 (`www.yodu.org`), 阅读库子 (`www.yuedsk.com`), 文桑小说 (`www.wensang.net`), 乐文阁网 (`www.lewenge.cc`), 三五中文 (`www.xkushu.com`), 蚂蚁阅读 (`wap.imayitxt.com`), 双零电子 (`www.wrlwx.com`), 歌书网吧 (`www.gashuw.com`), 蚂蚁阅读 (`www.mayitxt.org`), 九五书包 (`www.95dushu.net`). All ten descriptors are present in the pinned branch's public-source campaign asset; static inspection found no `<js>`/`@js:` markers and no non-empty `jsLib`, `mainJs`, `loginCheckJs` or `coverDecodeJs` fields in these ten descriptors. The existing security preflight remains mandatory.
- **Allowed paths:** `integration-contract/src/main/kotlin/app/badcat/engine/SourceRuntime.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceSearchService.kt`; `app/src/main/java/app/badcat/client/runtime/BadcatReadingEngineFactory.kt`; `app/src/androidTest/kotlin/app/badcat/client/runtime/PublicLegadoSourcesEndToEndInstrumentedTest.kt`; this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No workflow, branch, importer, UI, APK packaging or unrelated runtime changes.
- **Instrumentation requirements:** capture per-source search total elapsed; gateway/request phase elapsed; actual transport `SourceHttpResponse.callTime` when a response exists; parser elapsed and candidate count; per-Rhino evaluation count/elapsed/result code; HTTP status or typed failure category; and whether the stage timed out. Record only source host/name, descriptor digest and aggregate timing/status fields. Never record full URL/query, headers, cookies, tokens, response bodies, script text, or book-result personal data.
- **Execution design:** add an opt-in, null-by-default diagnostic observer so production behavior is unchanged when diagnostics are absent. Add a dedicated search-only Android instrumentation test for this ten-source cohort, use the existing corpus and security preflight, preserve TLS/hostname verification and cancellation, and use a bounded 60s outer diagnostic stage cap so the old 20s harness cap does not hide whether the transport/runtime reaches its own deadline. Do not run explore, detail, TOC, chapter content, or the eight-category acceptance in this task.
- **Compatibility/security risks:** diagnostic callbacks must not change success/failure/cancellation semantics; timing must use monotonic clocks; callback failures must not fail searches; never log secret-bearing request data; never execute sources blocked by existing script/sensitive-data preflight; do not bypass certificate validation, HTTP→HTTPS safety, redirect downgrade protection, Rhino instruction limits, or cancellation.
- **Required tests:** contract tests for observer events on request success/failure and parse success/failure; verify diagnostics-disabled behavior remains identical; verify observer exceptions are swallowed without altering results; app unit coverage for runtime-evaluation observation; instrumented test asserts the exact ten target descriptors are selected once and emits one redacted per-source report entry each.
- **Validation boundary:** real public-source search is Layer 2 and is explicitly authorized by the user for this narrow ten-source diagnostic. It is not authorization for eight-category full acceptance. No CI/workflow may be triggered without a separate explicit CI instruction; no workflow edits. The available GitHub connection exposes repository reads/writes but no workflow-dispatch action, so actual Android instrumentation execution may remain blocked until an authorized execution path is available. Do not claim real-source results until the instrumented test actually runs and its artifact is inspected.
- **Exit criteria:** instrumentation and redacted report format are committed; exact ten sources are accounted for as attempted, security-blocked or absent; per-source request/transport/parser/Rhino timing is captured where available; failures retain typed categories and bounded diagnostics; exact SHA and execution evidence are recorded. Status initially **REGISTERED / NOT VERIFIED**.


### Implementation checkpoint — R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011

- **Exact code/test HEAD:** `a4e12521682d757421f742d61a2e608fb09ba969`; branch `integration/legado-upstream-runtime`; pinned upstream unchanged. Branch ref was verified against this exact SHA before this checkpoint.
- Added opt-in `SourceRuntimeDiagnostics` with per-HTTP-request, `REQUEST` and `PARSE` events. The transport decorator records each actual request's elapsed time, HTTP status or typed failure/cause class (including timeout and cancellation); search-phase events record gateway/request elapsed time and `SourceHttpResponse.callTime`; parser events record elapsed time, candidate count and typed outcome. Monotonic `System.nanoTime()` is used.
- Added opt-in Rhino evaluation observation around the real delegated runtime, recording count, elapsed time and result/error code. It preserves cancellation and delegates persistent get/put variables unchanged. The concrete Rhino runtime—not the observer wrapper—is registered with `HostSourceLifecycleCoordinator`, preserving `clearSourceState()` invalidation behavior.
- Diagnostic correlation uses SHA-256 source identity keys; events do not carry plaintext source IDs, request URLs, headers, cookies, bodies or script text. Observer exceptions are swallowed and do not change search/runtime results.
- Added contract tests for request+parse phase timing, transport call time, typed request failure, HTTP 403 capture, parser failure, observer exceptions, hashed identity and cancellation propagation. Added App unit tests for HTTP transport timing/status/failure-cause/cancellation and Rhino timing/failure/observer/cancellation. The dedicated API 35 search-only instrumentation report now includes per-request count, elapsed total, HTTP status/failure codes, parser metrics and Rhino metrics for the ten historical timeout sources; it uses a 65s bounded stage, the existing sensitive-data/script preflight, and device-protected storage so it does not modify the user's normal source catalog/cookies.
- **Changed paths:** `SourceRuntime.kt`, `SourceSearchService.kt`, `SourceSearchServiceTest.kt`, `BadcatReadingEngineFactory.kt`, `BadcatReadingEngineFactoryTest.kt`, `PublicLegadoSourcesEndToEndInstrumentedTest.kt`, this audit and the runtime overview.
- **Static target-cohort review:** all ten historical timeout descriptors exist exactly once in the checked-in 80-source corpus. None contains `<js>`/`@js:`, a non-empty `jsLib`, `mainJs`, `loginCheckJs` or `coverDecodeJs`, or the current sensitive-data preflight markers. The preflight remains active at runtime; no script/security check was removed.
- **Validation:** tests are authored but **not executed**. No CI/workflow was triggered or cancelled; push workflow lookup for exact HEAD returned no runs. No live-source request has been sent, so there is no fresh real-source result yet.
- **Execution blocker:** the checked-in `shared-validation-suite.yml` does not invoke `PublicLegadoSourcesEndToEndInstrumentedTest`; it only has unrelated unit/API28/API35 Rhino and storage probes. The Android build's manual `run_eight_category_acceptance=true` route invokes broad second-layer Reader + eight-category acceptance, not this narrow search-only test. The available GitHub connection has no workflow-dispatch action. No workflow was added or modified because this task's allowlist excludes workflows and the user has not separately authorized a CI/workflow change. A dedicated narrow execution path is therefore still required before real data can be collected.
- **Status:** TELEMETRY IMPLEMENTED / INSTRUMENTATION AUTHORED / NOT EXECUTED / NOT VERIFIED. This task does not establish that any historical timeout source now succeeds or that any timeout root cause has been resolved.


### Execution-path authorization update — 2026-12-08

- User explicitly authorized creation and triggering of a dedicated GitHub workflow restricted to the ten-source search timing instrumentation in task #011. This expands the prior workflow-exclusion allowlist only for one new workflow file; existing workflows must remain untouched.
- Authorized workflow path: `.github/workflows/search-timeout-diagnostic.yml`. It must run only `PublicLegadoSourcesEndToEndInstrumentedTest#recordsRealSearchPhaseTimingsForHistoricalTimeoutCohort` on an API 35 emulator, restore the exact pinned Rhino artifact, and upload only the instrumentation result plus the filtered `BadcatSearchTiming` log. It must not invoke shared validation, Layer 1 suite, Reader acceptance, eight-category acceptance, APK/DEX validation, or any other tests.
- The GitHub integration exposes repository read/write and run/artifact inspection but no Actions workflow-dispatch operation. Do not create a push trigger on `integration/legado-upstream-runtime`, because that would also trigger the existing `android-build.yml` first-layer workflow. The new workflow is therefore manual-dispatch only; its creation can be completed here, but the actual dispatch must use GitHub Actions UI unless a dispatch-capable integration becomes available. No run or live request is claimed until a run is observed.
- **Status:** EXECUTION WORKFLOW AUTHORIZED / WORKFLOW CREATION PENDING / LIVE DATA NOT COLLECTED.


### Dedicated workflow created — 2026-12-08

- Added `.github/workflows/search-timeout-diagnostic.yml` in commit `8e5f2a4010bac87394c4ba7ef0dd6af5b4e12ffa`; workflow blob `fa468a8b60d7ae3c22de68a28437ec788f4c86b6`. Branch HEAD verified equal to that commit.
- Workflow is intentionally manual-dispatch only and runs exactly `PublicLegadoSourcesEndToEndInstrumentedTest#recordsRealSearchPhaseTimingsForHistoricalTimeoutCohort` on API 35 after verifying pinned Legado and restoring pinned Rhino. It uploads the redacted `BadcatSearchTiming` log and instrumentation reports. It does not call existing validation workflows or eight-category acceptance.
- No existing workflow was modified. No push trigger was added, because that would also start the existing `android-build.yml` on this branch.
- **Dispatch blocker:** repository default branch is `main`; GitHub requires a `workflow_dispatch` workflow file to exist on the default branch before it can be manually dispatched. This repository's GitHub integration exposes no workflow-dispatch operation, and the user has prohibited writes to `main`. Therefore the workflow is present on the authorized integration branch but cannot yet be dispatched from the available interface. Push-run lookup for the workflow commit returned no runs. No Android instrumentation ran and no live-source request was sent.
- **Status:** WORKFLOW CREATED / NOT DISPATCHABLE FROM CURRENT BRANCH + TOOLING / LIVE DATA NOT COLLECTED. Do not claim results.


## Scope registration — fast-path exact AnalyzeUrl key/page URL expressions (2026-12-08)

- **Task ID:** `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`
- **Starting exact HEAD:** `909080199ead01623114740439f8e20b7a3e6a03`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** the ten historical search-timeout descriptors contain only exact `{{key}}` / `{{page}}` identifiers in their URL templates (some contain only one). The current `RhinoEmbeddedUrlScriptEvaluator` sends both identifiers through the full per-source Rhino runtime, although the adapter already supplies `key` as a String and `page` as a numeric binding. These simple identifiers require no JavaScript operators, source state, or host APIs.
- **Goal:** avoid constructing/evaluating a Rhino source scope for exact trimmed `key` and `page` URL expressions while preserving the pinned AnalyzeUrl output semantics. `key` returns the exact supplied String; `page` returns its base-10 integer text, matching the runtime's primitive-result normalization. All other expressions continue through the existing bounded Rhino runtime.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoEmbeddedUrlScriptEvaluator.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoEmbeddedUrlScriptEvaluatorTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Required tests:** exact key and page fast-paths do not invoke the delegate; surrounding whitespace is handled; compound JavaScript expressions still delegate with the complete original source bindings; empty key and page boundary values preserve output; failures from non-fast-path scripts propagate unchanged.
- **Compatibility/security:** no general JavaScript interpretation is replaced; do not rewrite arbitrary expressions, selector syntax, JSON-path placeholders, @js, @regex, or @get/@put; do not add host bindings or weaken Rhino sandbox/timeouts. The fast-path is restricted to the two exact injected identifiers.
- **Validation boundary:** author focused App unit regressions only. No CI/workflow trigger, workflow edit, live network request, APK, or eight-category acceptance is authorized by this registration. Record exact HEAD and tests honestly.
- **Status:** REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED.


### Implementation checkpoint — R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012

- **Exact implementation HEAD:** `668c88284c3961a4e7394a9e359b1c039210ba25`; branch `integration/legado-upstream-runtime`; pinned upstream unchanged.
- `RhinoEmbeddedUrlScriptEvaluator` now resolves only exact trimmed `key` and `page` expressions directly from their already-injected primitive bindings. The page value is emitted as decimal text, matching the existing Rhino primitive-result normalization used by URL interpolation.
- All other expressions—including compound JavaScript, @js/@regex, selector and variable directives—continue through the existing bounded runtime/dispatcher. No sandbox, timeout, host-access or TLS policy was changed.
- Added App unit regressions for whitespace around exact identifiers, empty keyword, maximum Int page, no delegate invocation on the two fast paths, compound-expression delegation with the full binding set, and preservation of bounded Rhino failure codes.
- **Changed paths:** `RhinoEmbeddedUrlScriptEvaluator.kt`, `RhinoEmbeddedUrlScriptEvaluatorTest.kt`, this audit and `03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Validation:** tests authored but **not executed**. No CI/workflow was manually triggered or cancelled; no live-source request, APK, or Layer 2 acceptance was run. Automatic push-run lookup for the implementation commits returned no workflow runs.
- **Status:** IMPLEMENTED / FOCUSED TESTS AUTHORED / NOT VERIFIED. The optimization is not yet evidence that the ten live sources now complete successfully; a permitted focused test run and fresh ten-source observation are still required.


### Safety-gate refinement — 2026-12-08

- Full-descriptor static scan (not only `searchUrl`) of all ten cohort JSON records found only exact `key` / `page` embedded expressions and no `<js>`, `@js:`, `@regex:`, `@get:`, or `@put:` markers.
- The production fast-path is therefore additionally gated by a conservative scan of the complete mapped descriptor: any executable/stateful marker or any non-`key`/`page` embedded expression disables the optimization and retains Rhino evaluation. This prevents bypassing source-scope semantics for sources with script libraries, custom JS rules, or stateful template expressions.
- The regression suite now covers both the primitive-only full-descriptor case and the fail-closed behavior for a source with `mainJs` or another embedded expression.
- Final code/test commit: `7b9cf476fd9b9dbce1d2d0bef3d2faeb4f920127`. The implementation and tests remain **NOT EXECUTED**; this refinement does not upgrade the task to verified.


### Scope amendment — non-empty source script fields must disable primitive fast-path (2026-12-08)

- **Task ID:** `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`; branch remains `integration/legado-upstream-runtime`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Review finding:** the initial full-descriptor guard only looked for executable markers and embedded templates. A plain JavaScript body in `mainJs` or `jsLib` has no required marker, so it could incorrectly pass the guard. The existing `mainJs = "var key = ..."` regression would expose this defect.
- **Correction implemented:** any non-empty `jsLib`, `mainJs`, `loginCheckJs`, or `coverDecodeJs` disables the fast-path unconditionally. The existing conservative scan remains for every other descriptor field and raw JSON. Do not infer script absence from missing marker tokens.
- **Required regressions:** plain unmarked `mainJs`, `jsLib`, `loginCheckJs`, and `coverDecodeJs` each delegate to the bounded Rhino runtime; empty/whitespace-only script fields may retain fast-path; compound embedded expressions and each executable marker (`<js>`, `@js:`, `@regex:`, `@get:`, `@put:`) continue to delegate. Explicit marker regressions were added in commit recorded below.
- **Risk:** bypassing source initialization or shared scope setup can change upstream JS state and side effects. This correction is fail-closed and only affects the optimization eligibility test; it does not change Rhino semantics or limits.
- **Allowed paths unchanged:** `RhinoEmbeddedUrlScriptEvaluator.kt`, its direct App unit test, this audit, and `03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Validation:** author focused App tests only in this amendment. No CI/workflow trigger, live network, APK, or Layer 2 activity is authorized. Status **AMENDMENT IMPLEMENTED / REGRESSIONS AUTHORED / NOT VERIFIED**. Plain-JavaScript guard correction is in production commit `42a73a3a8e59bdd6a86ac6b7dbddd45727568f29`, its four-field regression is in `b8587c3b5ac454b24c5c8169c1d411f40430c75c`, and executable-marker regressions are in `049dc693e3edcba9d7c51f56bdc5f716d0cdf8ff`.


### Implementation checkpoint — fail-closed plain-JS guard correction (2026-12-08)

- **Production commit:** `42a73a3a8e59bdd6a86ac6b7dbddd45727568f29`.
- **Regression-test commit:** `b8587c3b5ac454b24c5c8169c1d411f40430c75c`.
- **Review finding corrected:** marker-only scanning was insufficient because `jsLib`, `mainJs`, `loginCheckJs`, and `coverDecodeJs` are plain executable JS bodies and need not contain `<js>` or `@js:`. The earlier test fixture with a plain `mainJs` would have exposed this; it is now covered explicitly for all four fields.
- **Current guard:** any non-empty source JS body disables the primitive fast-path before scanning the remaining descriptor fields; whitespace-only/empty bodies do not. All other expressions continue through the bounded Rhino runtime.
- **Tests authored:** plain JS body exclusion for all four fields; whitespace-only source fields retain primitive fast-path; non-primitive embedded expressions delegate; existing compound-expression, error propagation, exact key/page and primitive-only descriptor tests remain.
- **Validation:** source and test files were re-read after commit and the logic/test structure reviewed. **No tests have been executed**. No workflow or CI was triggered; commits use `[skip ci]`. No live-source, APK, or Layer 2 validation.
- **Status:** IMPLEMENTATION CORRECTED / TESTS AUTHORED / NOT VERIFIED. Do not infer the ten real-source timeouts are fixed until authorized Layer-1 tests and a later separately authorized real-source run prove it.


## Scope registration — source-entry timeout and post-timeout recovery (2026-12-08)

- **Task ID:** `R3-SOURCE-ENTRY-RECOVERY-20261208-013`
- **Starting exact branch HEAD:** `bd610caa087af49e36cbd78ae501dc75dc047b8b`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Problem statement:** raising the per-source search deadline and bounding Rhino script execution does not prove a source can be entered or that a later attempt can recover. Static inspection found `RhinoSourceScriptRuntime.evaluate()` acquires the process-wide per-source `Mutex` before entering its inner `withTimeout(timeoutMillis)`; time spent waiting for that mutex is therefore outside the evaluation deadline. The current focused runtime tests do not include an explicit same-source timeout-then-retry regression.
- **Goal:** ensure the configured runtime deadline covers same-source lock acquisition and evaluation; preserve caller cancellation; ensure a timed-out/cancelled attempt releases the per-source lock and restores temporary request bindings so a subsequent evaluation can proceed without inheriting stale request context.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; this task audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No UI/catalog/importer/workflow/Gradle/other runtime paths unless a separately registered code review proves they are required.
- **Pre-change evidence:** the `sourceLocks.computeIfAbsent(source.id) { Mutex() }.withLock { ... }` is entered before the inner script `withTimeout`; script-scope request bindings are restored in a `finally` around script execution. `SourceReadingEngine.findSource()` reloads the source descriptor for each operation, so a prior failed search does not inherently mark the source disabled. These observations do not prove that all UI entry paths are healthy.
- **Pinned upstream boundary:** keep the pinned Rhino instruction observer and upstream script semantics unchanged. The per-source mutex/deadline is a Badcat host serialization boundary, not a new upstream API. Do not weaken Rhino instruction limits, HTTP timeouts, TLS/hostname validation, redirect policy, or cancellation.
- **Required regressions:** (1) a caller queued behind a held same-source mutex returns `RULE_TIMEOUT` within the configured deadline; (2) releasing the lock permits a later evaluation to succeed; (3) a Rhino script timeout is followed by a successful evaluation on the same source; (4) request-scoped bindings are restored after timeout; (5) caller-initiated cancellation propagates as cancellation and is not converted to `RULE_TIMEOUT`; (6) a different source remains independently executable while one source is queued.
- **Validation boundary:** focused App unit regressions only for this slice. Do not run CI/workflows, live-source tests, APK builds, Android API/device tests, or Layer 2/eight-category acceptance without separate authorization. Do not cancel existing runs.
- **Exit criteria:** lock wait and script execution share one bounded deadline; timeout and cancellation semantics are distinct; same-source retry and cross-source isolation are covered; complete diff is reviewed; exact HEAD and test execution status are recorded.
- **Status:** REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED.


### Implementation checkpoint — R3-SOURCE-ENTRY-RECOVERY-20261208-013

- **Exact code/test HEAD:** `46a7fad03ab86b406b6d40547a7442fc2b9808c2`; branch `integration/legado-upstream-runtime`; pinned upstream unchanged.
- `RhinoSourceScriptRuntime.evaluate()` now places per-source mutex acquisition under the configured outer timeout, so time queued behind another same-source evaluation is bounded. The existing inner Rhino timeout and instruction observer remain in place.
- Timeout mapping now checks the parent evaluation context before converting `TimeoutCancellationException` to `RULE_TIMEOUT`; caller/user cancellation remains cancellation rather than a source-rule failure.
- Added focused App regressions for: script timeout followed by same-source success; restoration of request-scoped `key`/`result` bindings after timeout; caller cancellation propagation; a queued request timing out while a deliberately non-cooperative same-source callback holds the mutex; independent execution of another source; and successful same-source retry after the blocked callback unwinds.
- **Changed implementation/test paths:** `RhinoSourceScriptRuntime.kt`; `RhinoSourceScriptRuntimeTest.kt`. Registration remains in this audit and the runtime overview. No UI, catalog, importer, workflow, Gradle or unrelated runtime files changed.
- **Review boundary:** this closes a confirmed host-runtime deadline gap; it does not yet prove every Badcat UI route can open a source, nor that every source initialization failure is recoverable. It does not establish the ten public-source timeouts are fixed.
- **Validation:** focused tests are authored and source-reviewed but **not executed**. No CI/workflow was triggered or cancelled; no live-source request, APK, device/API matrix or Layer 2 acceptance was run.
- **Status:** IMPLEMENTED / REGRESSION TESTS AUTHORED / NOT VERIFIED. Next step is to audit the actual source-selection → search/detail UI entry path and add only separately registered tests/fixes for any confirmed UI integration defect.


## Scope registration — single-pass book detail and TOC entry (2026-12-08)

- **Task ID:** `R3-BOOK-ENTRY-SINGLE-DETAIL-20261208-014`
- **Starting exact HEAD:** `7b904a71a006950f7c2f2b23511210539675021c`; branch `integration/legado-upstream-runtime`; pinned upstream `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Confirmed issue:** `SourceBookActivity.loadBook()` launches `bookDetailWithFallback()` and `chaptersIncrementalWithFallback()` concurrently. In `SourceReadingEngine`, the latter independently calls `detailService.load()` before `tocService.load()`. A single book-entry action therefore issues duplicate detail work and can serialize duplicate Rhino evaluations on the same source lock, increasing latency and contention exactly where the user is trying to enter a book.
- **Goal:** reuse the one successful `BookDetail` result (including its `tocUrl` and `name`) to start TOC loading without fetching/parsing the detail page a second time; preserve the existing incremental chapter callback, UI, error display and retry behavior.
- **Allowed paths:** `integration-contract/src/main/kotlin/app/badcat/engine/ReadingEngine.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/SourceReadingEngine.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceReadingEngineTest.kt`; `app/src/main/java/app/badcat/client/SourceBookActivity.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Compatibility design:** add a default `ReadingEngine.chaptersFromDetail(...)` method delegating to the existing fallback method so legacy adapters remain source-compatible; override it in `SourceReadingEngine` to call `SourceTocService.load(source, bookUrl, detail.tocUrl, key=detail.name)` directly. Keep `chaptersIncrementalWithFallback` unchanged for all existing callers.
- **Required regressions:** verify the new method does not call `SourceBookDetailService.load` again; verify exact detail `tocUrl` and `name` flow to TOC resolution; verify incremental partial callbacks and failure propagation; verify legacy default method still delegates through the prior contract. Review every `ReadingEngine` implementer/caller and the Activity's detail-failure and TOC-retry states.
- **Risks:** avoid breaking old adapters, avoid losing the fallback book title, avoid requesting TOC after detail failure, avoid duplicate error messages or disabling an existing readable chapter list, and preserve cancellation. No UI redesign or source-specific workaround.
- **Validation boundary:** focused integration-contract/App unit tests only when execution is separately authorized; no CI/workflow, live source, APK, device/API matrix or Layer 2 activity under this registration. Do not cancel existing runs.
- **Status:** REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED.


### Implementation checkpoint — R3-BOOK-ENTRY-SINGLE-DETAIL-20261208-014

- **Exact code/test HEAD:** `ae5033b9e12a0ac7ab440a9629e514214e7eeb99`; branch `integration/legado-upstream-runtime`; pinned upstream unchanged.
- Added `ReadingEngine.chaptersFromDetail()` with a compatibility default that delegates to the existing `chaptersIncrementalWithFallback()`; production `SourceReadingEngine` overrides it to load TOC directly from the supplied detail's `tocUrl` and `name`, without another detail request.
- `SourceBookActivity.loadBook()` now loads detail once, then starts incremental TOC from that exact detail result. If detail fails, it does not start a duplicate TOC/detail operation; it presents an explicit detail retry while retaining any already loaded chapters. Existing TOC failure retry and partial chapter rendering remain.
- Updated the pinned fixture flow to assert search + exactly one detail + TOC + chapter-content requests (4 total), and to verify incremental partial chapter callbacks.
- **Changed paths:** `ReadingEngine.kt`, `SourceReadingEngine.kt`, `SourceReadingEngineTest.kt`, `SourceBookActivity.kt`, this audit and runtime overview.
- **Validation:** focused tests authored and static caller/diff review completed; tests **not executed**. No CI/workflow was triggered or cancelled; no live-source request, APK, device/API matrix or Layer 2 acceptance.
- **Status:** IMPLEMENTED / REGRESSION AUTHORED / NOT VERIFIED. This removes a confirmed duplicate detail request in the Badcat book-entry path; it does not prove every real source's detail/TOC rules work or that all source-entry failures are resolved.


## Scope registration — dedicated Layer-1 GitHub workflow (2026-12-08)

- **Task ID:** `R3-LAYER1-DEDICATED-WORKFLOW-20261208-015`
- **Starting exact HEAD:** `a5d13901c0d7bad72021928ead64163720c20595`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **User authorization:** user explicitly requested “换工作流” after authorizing validation. This supersedes the prior no-workflow restriction only for creating a dedicated first-layer workflow; it does not authorize changing existing workflows, Layer 2, or eight-category acceptance.
- **Reason:** `.github/workflows/layer-3-runtime.yml` is a reusable caller of the broad shared suite, which includes Layer-2 jobs and an old-run cancellation job; `search-timeout-diagnostic.yml` performs real-source/API-35 instrumentation. Neither is a safe entry point for the currently authorized Layer-1 scope.
- **Exact target:** add `.github/workflows/layer-1-runtime-validation.yml`, with `workflow_dispatch` and a narrow push path trigger on `integration/legado-upstream-runtime`. The workflow file's own push path allows its creation commit to launch this exact Layer-1 run without an empty commit or a server.
- **Only four validation items:** (1) `:integration-contract:verifyPinnedLegadoRuntimeJar` and `:integration-contract:test`; (2) restore and bytecode-verify the fixed API-28-safe pinned Rhino artifact; (3) run the existing restricted Rhino host/WebView bridge unit-test class allowlist; (4) run `.github/scripts/run-third-category-unit-tests.sh` for Third-category App unit tests.
- **Required workflow properties:** verify exact `GITHUB_SHA` and pinned upstream SHA; use GitHub-hosted runner/JDK 21/Gradle 8.14.4; `cancel-in-progress: false`; upload JUnit and retry diagnostics; do not run APK assembly, instrumentation/emulators, live sources, broad shared suite, Layer 2, or eight-category acceptance.
- **Allowed paths:** the new workflow file, this task audit, and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. Do not edit existing workflow files or cancel any run.
- **Execution boundary:** the user asked to switch workflow and start validation. The new workflow may start only the four Layer-1 items above. A push trigger on the workflow file is intentional; no empty commit, manual API workaround, server, or other workflow trigger.
- **Exit criteria:** workflow file and documentation are committed to the active branch; verify exact branch HEAD and that the new workflow run is created for that commit; inspect all four job steps and their exact-head results. A queued/running workflow is not a pass.
- **Initial status:** REGISTERED / IMPLEMENTATION PENDING / NOT VERIFIED.


### Implementation and execution checkpoint — R3-LAYER1-DEDICATED-WORKFLOW-20261208-015

- Added `.github/workflows/layer-1-runtime-validation.yml` in commit `60308836958b22546bba0c8a298c0e33b29cb6e1`; exact workflow blob `2ea192219096b5d14648be7bb22f7c3dbc90266c`.
- The workflow has only the four registered Layer-1 validation groups, exact Badcat/pinned-Legado SHA checks, and `cancel-in-progress: false`. It has no APK build/package, emulator/instrumentation, live-source, shared-suite, Layer-2 or eight-category steps. Existing workflows were not edited and no existing run was cancelled.
- GitHub Actions run: `47908787923`, event `push`, exact head `60308836958b22546bba0c8a298c0e33b29cb6e1`; workflow was confirmed active and the run was created successfully.
- Initial job inspection: exact checkout, pinned upstream SHA verification and JDK setup passed; Android SDK setup was in progress at checkpoint. Remaining three validation groups had not started yet.
- **Status:** WORKFLOW COMMITTED / CI RUNNING / VALIDATION NOT YET VERIFIED. Results must be read from run `47908787923`; do not infer pass from workflow creation or queued steps.


### User correction — keep validation in the existing Build workflow (2026-12-08)

- User clarified: do not create/use another branch; put the first-layer validation in the existing Build workflow.
- Supersedes the earlier proposal to retain a separate `.github/workflows/layer-1-runtime-validation.yml`. Do not create a new branch; continue only on `integration/legado-upstream-runtime`.
- Existing `.github/workflows/android-build.yml` already contains contract tests, pinned Rhino artifact restore/verification, and Third-category App unit tests. Its first-layer job does not yet run the restricted Rhino host/WebView bridge class allowlist. Add that focused test step to the existing first-layer job, then delete the temporary dedicated workflow file.
- Preserve existing Build workflow behavior: normal push runs first-layer only; all eight-category steps remain gated behind explicit `workflow_dispatch` input `run_eight_category_acceptance=true`. Keep `cancel-in-progress: false`.
- The already-started temporary workflow run `47908787923` is an immutable run snapshot; do not cancel it. Let it finish as a one-off diagnostic while the corrected Build workflow starts on the next eligible push. Do not treat it as the canonical workflow after this correction.
- Allowed files amended: `.github/workflows/android-build.yml`, delete `.github/workflows/layer-1-runtime-validation.yml`, this audit, and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No other workflow/branch changes.
- Canonical future validation entry: existing `android-build.yml` / Build workflow, first-layer only. Layer 2 remains opt-in and unauthorized.


### Canonical Build workflow migration completed — 2026-12-08

- Branch remains `integration/legado-upstream-runtime`; current code/workflow commit at migration checkpoint: `85f4589d6ef1953de537b053e0624003fdb526df`.
- Added the restricted Rhino host/WebView bridge unit-test allowlist to `.github/workflows/android-build.yml` first-layer job (workflow blob `43eb027bd7214dd6af63ce3a9734442a3d1cd157`). The Build workflow now contains all four required first-layer groups: contract tests; fixed-version/API-28-safe Rhino artifact restore and bytecode verification; restricted Rhino host/WebView tests; Third-category App unit tests.
- Deleted temporary standalone `.github/workflows/layer-1-runtime-validation.yml`. No additional branch was created; no other workflow was modified; no existing run was cancelled.
- Canonical Build workflow run: `47909659761`, event `push`, exact SHA `85f4589d6ef1953de537b053e0624003fdb526df`, status IN_PROGRESS at checkpoint. Because this is a push event, `run_eight_category_acceptance` is not enabled; eight-category/Layer-2 steps remain gated off.
- Earlier temporary standalone run `47908787923` failed at `Run contract tests`; subsequent steps were skipped. It is not the canonical workflow and is not a pass. Earlier Build run `47908787527` on the temporary workflow-creation SHA also failed at contract tests. Inspect logs and exact-HEAD reports from canonical run `47909659761` before claiming validation results.
- **Status:** CANONICAL WORKFLOW = BUILD / FIRST LAYER RUNNING / VALIDATION NOT VERIFIED.


## Scope registration — repair first-layer contract test failures (2026-12-08)

- **Task ID:** `R3-LAYER1-CONTRACT-TEST-REPAIR-20261208-016`
- **Starting exact HEAD:** `82b000a3ad8185df534163fc2efa9d2de2197983`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger/evidence:** canonical Build run `47909659761` failed in `:integration-contract:test`: 558 tests completed, 3 failed. The failing cases are `LegadoUrlResolverTest.matchesPinnedTypedUrlOptionCoercionForHeadersBodyTimeoutAndRetry`, `SourceRequestFactoryTest.rejectsEscapeCharsetUntilDecoderIsImplemented`, and `SourceSearchServiceTest` initialization due to `diagnosticObserverExceptionsDoNotChangeSearchResult()` returning a non-void value.
- **Pinned-source audit:** upstream `app/src/main/java/io/legado/app/model/analyzeRule/AnalyzeUrl.kt` defines `UrlOption.retry: Int?`, `getRetry() = retry ?: 0`, and maps `charset == "escape"` to the legacy `EncoderUtils.escape` path. Upstream `app/src/main/java/io/legado/app/utils/EncoderUtils.kt` implements that encoder. The local nullable-Int Gson fixture currently resolves the string token `"2"` as 2; the existing test's expectation/comment must be corrected to the observed pinned-compatible behavior rather than changing runtime coercion without evidence. `SourceHttpRequestClient.readResponse` treats `escape` as a request-encoding marker, not a Java Charset for response decoding.
- **Goal:** repair only the three failing contract tests so their assertions and JUnit signatures accurately express the pinned upstream behavior and current implementation; do not alter production behavior to satisfy stale assertions.
- **Allowed paths:** `integration-contract/src/test/kotlin/app/badcat/engine/LegadoUrlResolverTest.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceRequestFactoryTest.kt`; `integration-contract/src/test/kotlin/app/badcat/engine/SourceSearchServiceTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Required changes/tests:** assert the actual pinned-compatible retry coercion for the nullable `Int?` option; assert `escape` is accepted and preserved as the request encoding marker (with encoding behavior already covered by `LegadoUrlParameterEncoderTest`); make the diagnostics test a JUnit-4-compatible void/Unit test while preserving the assertion that observer exceptions cannot alter search results. Run the focused contract tests, then the authorized existing Build workflow's four Layer-1 groups on the exact resulting HEAD.
- **Risks/guardrails:** do not weaken URL encoding, response decoding, source security, runtime behavior, or tests unrelated to the three failures. No production code, Gradle, workflow, branch, APK, instrumentation, live-source, Layer-2, or eight-category acceptance changes. Do not cancel existing CI runs. Existing Build workflow remains the only validation workflow; normal push must remain first-layer-only.
- **Secondary CI observation:** the `Upload third-category unit test retry diagnostics` step also reported no files because the contract-test failure prevented the Third-category App test step from running. Record this as a conditional artifact-path/reporting issue; do not modify the workflow in this task.
- **Status:** IMPLEMENTED / CONTRACT TESTS PASS ON EXACT HEAD `5ff586f`; FIRST LAYER BLOCKED BY THIRD-CATEGORY APP UNIT FAILURE IN RUN `47910572234` / NOT COMPLETE.


### Exact-SHA result — R3-LAYER1-CONTRACT-TEST-REPAIR-20261208-016

- **Implementation commit / tested HEAD:** `5ff586f3092dc237600fa996c3379dcbeece5ede`.
- **Build run:** `47910572234`; terminal conclusion FAILURE. `:integration-contract:test` passed; fixed Rhino dependency restore/verification passed; restricted Rhino host/WebView bridge tests passed.
- **Third-category App unit suite:** `596 tests completed, 1 failed`. Failure: `BadcatSourceHttpGatewayFactoryAjaxTest.timedOutSourceEvaluationReleasesItsLockAndAllowsSameSourceRetry`; expected `true:true:ready:4`, actual `false:false:ready:4`. This is a real binding-cleanup regression, not an external Maven 429. JUnit artifact `16100698425`; retry diagnostics artifact `16100773173`.
- **Second layer:** both approval-gated jobs were skipped. No Layer-2/eight-category acceptance ran.
- **Workflow scope observation:** step 3 pinned upstream source verification and step 21 Rhino extension source restoration ran without the Layer-2 gate; additional second-layer preflight steps were placed before the first-layer host/App tests. Correct this under Task 018, not by broadening Task 016.
- **Status:** Task 016's three contract-test repairs are implemented and their contract suite passed; overall first-layer acceptance remains blocked by Task 017 and workflow sequencing correction Task 018.

## Scope registration — R3-LAYER1-APP-UNIT-FAILURE-REPAIR-20261208-017

- **Starting exact HEAD:** `5ff586f3092dc237600fa996c3379dcbeece5ede`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Evidence:** Build run `47910572234`, Third-category App suite: 596 tests, 1 failure. The retry test expected request bindings to be absent after timeout, but got `false:false:ready:4`; the source-global `sourceInitialized` correctly remained `ready`.
- **Goal:** distinguish own properties from inherited properties when snapshotting request-scoped Rhino bindings. Restore only pre-existing own bindings; delete temporary request bindings that did not exist as own properties before evaluation. Preserve source-global declarations and shared source state.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; this audit and the relevant required checklist.
- **Required tests:** add a successful-request cleanup regression; keep and pass the timeout/retry cleanup test; run the restricted Rhino host test allowlist and the complete Third-category App unit profile.
- **Risks/guardrails:** do not weaken the failing assertion; do not clear persistent mainJs/jsLib globals; do not change timeout duration, cancellation, lock semantics, HTTP behavior, security policy or unrelated APIs.
- **Exit criteria:** both binding cleanup tests pass, third-category suite reports zero failures/errors, and the exact-head Build first-layer four groups pass. No Layer-2 activity.
- **Status:** IMPLEMENTED / FOCUSED REGRESSION TEST ADDED / CI PENDING / NOT VERIFIED

## Scope registration — R3-LAYER1-WORKFLOW-SEQUENCING-20261208-018

- **Starting exact HEAD:** `5ff586f3092dc237600fa996c3379dcbeece5ede`; pinned Legado unchanged.
- **Evidence:** Build run `47910572234` shows 'Verify pinned upstream Legado source' and 'Restore pinned Legado Rhino extension sources' executing outside the Layer-2 gate; optional Layer-2 preflight steps 9–15 and 19–25 appear before first-layer groups 3 and 4; second-layer reusable workflow jobs have no dependency on successful completion of the first-layer job.
- **Goal:** keep Layer 1 to exactly four groups and ensure all Layer-2 preflight/acceptance steps occur only after the four groups succeed and the explicit user-approved input is true. Make both second-layer jobs depend on successful first-layer validation.
- **Allowed path:** `.github/workflows/android-build.yml` only, plus this audit and the required checklists. No other workflow/branch changes.
- **Required verification:** inspect the complete workflow step order and every if condition; confirm ordinary push runs only the four Layer-1 groups; confirm second-layer steps/jobs are skipped; confirm a failed/incomplete Layer 1 cannot start second-layer work.
- **Risks/guardrails:** do not dispatch or run Layer 2; do not create workflows/branches; do not cancel existing runs; preserve `cancel-in-progress: false`; do not move APK/emulator/live-source/API inventory work into Layer 1.
- **Exit criteria:** exact-head Build run confirms all four Layer-1 groups run in order and second-layer jobs remain skipped on push; both second-layer jobs have an explicit `needs: first-layer-validation` success gate.
- **Status:** IMPLEMENTED / EXACT-HEAD BUILD CI PENDING / NOT VERIFIED


## 2026-12-08 execution checkpoint — Layer-1 CI repair continuation

- Checklist gate: the hard pre-task gate is committed in AGENTS.md, docs/required/00-MASTER-WORKFLOW.md, and the category checklist at 9abc693a0eb7e2c93c1fcce044f17099f88adfac. It applies to CI inspection, CI repair, workflow edits and reruns; unread/missing scope documentation is a hard stop.
- Starting branch/HEAD for this continuation: integration/legado-upstream-runtime / 9abc693a0eb7e2c93c1fcce044f17099f88adfac; pinned Legado remains 330e606c4d57e08adc056ff8ab7a4132c784da9a.
- Task 017 implementation: snapshotScriptScopeBindings now determines pre-existing bindings from Rhino own property IDs (getAllIds()) rather than has(), which can include inherited properties. Added a success-path regression where request key/result values must not shadow persistent source-global properties; the existing timeout/retry regression remains unchanged.
- Task 018 implementation: Build steps reordered so the four Layer-1 groups run consecutively before any Layer-2 preparation. Pinned upstream source verification and Rhino extension source restoration are gated as Layer 2. Every second-layer step explicitly checks all four Layer-1 step outcomes; both second-layer reusable jobs explicitly depend on successful first-layer-validation.
- Validation status at this checkpoint: implementation prepared; no new CI has been triggered yet. Exact-head Build run after this commit is required. Layer 2 remains unapproved and must stay skipped.

## 2026-12-08 workflow syntax correction checkpoint

- Build run 47914891640 was created for commit a9b64296fbf27b26c28aa7e640cad31cb5c54612 but failed before any Job was created; it is not a test execution and provides no validation result.
- Cause: the two reusable second-layer Job `needs` keys were emitted at top-level indentation. Corrected both to job-property indentation and changed the dependency result lookup to bracket notation for the hyphenated job id.
- No existing run was cancelled. Next verification must be an explicit Build `workflow_dispatch` with run_eight_category_acceptance=false because the workflow file is path-ignored on push. Layer 2 remains disabled.

## 2026-12-08 follow-up — Build YAML correction and stronger regression

- Commit a9b64296fbf27b26c28aa7e640cad31cb5c54612 triggered run 47914891640, which failed before creating any jobs. The cause was malformed top-level indentation for the two reusable jobs' needs keys. The corrected workflow now indents needs as a job property and uses bracket lookup for the hyphenated job id.
- Extended Task 017's inherited-global regression to exercise both a successful request and a timed-out request, then verify persistent inherited key/result values remain inherited (not shadowed) and the source remains usable.
- Because the Build workflow ignores workflow-only and docs-only pushes, this test-file update intentionally causes a new push run for the corrected workflow. Dispatch remains unavailable through the connected GitHub actions; the push event keeps run_eight_category_acceptance disabled. No Layer 2 is started.

## 2026-12-08 user instruction synchronization

- Removed the stale category-overview sentence restricting all work to `integration/legado-upstream-runtime` and forbidding writes to `main`, matching the user's explicit instruction to remove that first restriction. This does not itself authorize any particular target branch; each write still follows the current explicit target and pre-write HEAD/CAS checks.


## 2026-12-08 Task 017 CI failure diagnosis and correction

- Build run `47915147232` tested source snapshot `d891e8551cab33396492f62d7360da1b3da4ddaf` (the branch later received a docs-only commit `8aab2419debcb0d340361490a3aac28e9bdd5f56`). Contract tests and fixed-version Rhino dependency restore/verification passed. The restricted Rhino host suite failed during Kotlin compilation before executing tests: `ScriptBindings.getAllIds()` is not exposed by the pinned HtmlUnit Rhino type; app compilation reported an unresolved reference at `RhinoSourceScriptRuntime.kt:394`. The third-category App suite was skipped as a consequence. The second-layer jobs and all second-layer steps remained skipped.
- Correction: use the public `Scriptable.getIds()` API exposed to Kotlin as `scope.ids` to enumerate own script-scope IDs. This keeps the registered Task 017 behavior: inherited properties are not mistaken for own request bindings; request-only own properties are deleted during restore, while pre-existing own values are restored. No timeout, cancellation, mutex, HTTP, security, workflow or test assertions are changed.
- Validation after correction: pending a single Build run on the corrected exact HEAD. Layer 2 remains unapproved and must stay skipped.


## Scope registration — R3-LAYER1-APP-UNIT-ASSERTION-REPAIR-20261208-019

- **Starting exact HEAD:** `e563ed24f631f0331b765d8579da996a8acba3c2`; branch `integration/legado-upstream-runtime`; pinned Legado `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Build #5319 / run `47916141756`, SHA `0ad9f17cca02e26aab723419db8a5faccae1e4e8`, App suite 597 tests / 2 failures. JUnit artifact `16103601373`; retry diagnostic artifact `16102309560`. The first regression used top-level `this` although Rhino continuation evaluation exposes it as undefined; the second expected absent globals even though the source scope resolves inherited `key/result` names. These are invalid test assumptions, not yet evidence of a production binding leak.
- **Goal:** correct test assertions to prove request-time values and post-evaluation restoration to persistent source globals after both success and timeout. Use all own property IDs when snapshotting, not only enumerable IDs.
- **Allowed paths:** `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`; `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- **Required tests:** run the two named regressions focused; then use the existing Build workflow for the four Layer-1 groups on the exact new code HEAD. Do not create/change workflows, do not run APK/device/real-source/Layer-2 checks.
- **Risks:** preserve persistent source globals, remove only request-local own shadows, preserve same-source retry and timeout/cancellation behavior. Build #5320 on SHA `e563ed24f631f0331b765d8579da996a8acba3c2` is active and must be left intact; its results apply only to that SHA.
- **Acceptance:** both tests pass with semantic post-success/post-timeout values, third-category suite has zero failures/errors, and all four first-layer groups pass on the same exact new SHA. Layer 2 remains skipped.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.


### Task 019 amendment — own-property detection API correction (2026-12-08)

- **Amendment starting HEAD:** `8284f40ea99a6aab557f4ec8825a567992225156`; branch `integration/legado-upstream-runtime`; pinned Legado unchanged.
- Build #5323 / run `47919029674` failed before running the restricted host tests: Kotlin could not resolve `ScriptBindings.getAllIds()` at `RhinoSourceScriptRuntime.kt:394`; contract tests and pinned Rhino dependency verification passed; App suite skipped.
- Re-audited the exact pinned Rhino source identified by `third_party/htmlunit-core-js-5.3.0-legado.4/SOURCE.md`: Rhino fork commit `76460c0312bfd351df6f2bb11168102cdb54170a`. `TopLevel.getAttributes(name)` checks `super.get(name,this)` first and otherwise delegates to `globalThis.getAttributes(name)`. Since `globalThis.getAttributes` queries its own slot table, it distinguishes own properties from properties inherited through the shared-global prototype while including non-enumerable own properties. Missing own slots throw `EvaluatorException`.
- **Implementation correction:** replace the unsupported `getAllIds()` enumeration with per-name `scope.getAttributes(name)`; catch only `EvaluatorException` to classify a binding as absent. Keep value capture through `scope.get(name, scope)` only when the own slot exists. This preserves the Task 019 contract without depending on enumerable IDs.
- **Added regression:** non-enumerable own persistent `key/result` values and DONTENUM attributes must survive both success-path request replacement and timeout cleanup. Existing inherited-global and same-source retry tests remain required.
- **Allowed paths amended:** add `docs/required/03-LEGADO-RUNTIME.md` to the existing Task 019 documentation allowlist. All other Task 019 paths and exclusions remain unchanged.
- **Status:** DOCUMENTATION GATE AMENDED / CODE CHANGE NOT YET STARTED / NOT VERIFIED. No CI was triggered by this documentation-only registration update.


### Task 019 implementation checkpoint — own-slot API correction

- Replaced the unsupported `ScriptBindings.getAllIds()` call with the pinned fork's `TopLevel.getAttributes(name)` own-slot query. Only `EvaluatorException` is interpreted as absence; existing own values are still captured and restored, and temporary request-only values are deleted.
- Added `nonEnumerableOwnSourceGlobalsAreRestoredAfterSuccessAndTimeout`: defines non-enumerable persistent `globalThis.key/result`, verifies request values are visible during a request, and verifies persistent values plus DONTENUM attributes survive successful and timed-out evaluations.
- Existing inherited-global success/timeout coverage and same-source retry coverage remain unchanged.
- Changed source/test paths: `RhinoSourceScriptRuntime.kt`, `RhinoSourceScriptRuntimeTest.kt`.
- **Status:** IMPLEMENTED / REGRESSION ADDED / EXACT-HEAD BUILD CI PENDING / NOT VERIFIED. First-layer only; Layer 2 remains unauthorized.


### Task 019 amendment — distinguish request VarScope bindings from shared globalThis state (2026-12-08)

- **Amendment starting exact HEAD:** `094f7d31218f18a5a79be726103a3df870359613`; branch `integration/legado-upstream-runtime`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Build #5324 evidence:** run `47922354563`, exact SHA `094f7d31218f18a5a79be726103a3df870359613`; contract tests, fixed-version Rhino dependency verification, and restricted Rhino host/WebView bridge tests passed. Third-category App suite ran 601 tests and failed 3; second-layer jobs were skipped.
- **Exact failures:** `requestBindingsDoNotCreateOwnShadowsOfInheritedSourceGlobalsAfterSuccessfulEvaluation` (line 3067), `nonEnumerableOwnSourceGlobalsAreRestoredAfterSuccessAndTimeout` (line 3112), and `timedOutSourceEvaluationReleasesItsLockAndAllowsSameSourceRetry` (line 3175). JUnit report artifact `16106970220`; retry diagnostics artifact `16104698825`.
- **Failure messages:** all three expected the persistent strings from bare identifiers `key/result`, but received `:null` (the retry assertion received `:null:ready:4`). This is explained by the host contract in `RhinoSourceScriptRuntime.kt`: every evaluation installs request-local `key` and `result` bindings, using an empty key and null result when the caller does not provide them. Therefore bare `key/result` inside a later `evaluate()` are request bindings, not a reliable observation of persistent shared-global properties.
- **Pinned Rhino / host scope audit:** the fixed fork `mgz0227/htmlunit-rhino-fork@76460c0312bfd351df6f2bb11168102cdb54170a` implements `TopLevel.get/put/delete/getAttributes` against its execution-global object. Badcat `ScriptBindings.chainTo(..., sharedGlobalState)` deliberately makes the JavaScript-visible `globalThis/global` point at a separate per-source `SharedGlobalObject`, while request bindings are installed through the `ScriptBindings` execution VarScope. The two are intentionally distinct scopes.
- **Correct assertion contract:** request-time bare `key/result` must equal the request values; persistent values and property attributes must be inspected through `globalThis.key`, `globalThis.result`, and `Object.getOwnPropertyDescriptor(globalThis, name)`. Do not expect bare `key/result` in a subsequent `evaluate()` to reveal persistent values because the host injects defaults again.
- **Goal:** repair the three test assertions to inspect the correct scope while preserving the production request-binding snapshot/restore implementation unless further evidence shows a runtime defect. Rename the non-enumerable test to describe shared-global persistence accurately. Keep timeout/retry and request-time visibility assertions.
- **Allowed paths:** `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; `docs/required/03-LEGADO-RUNTIME.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`; `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`. Production runtime path remains allowed for Task 019 only if focused evidence demonstrates a production defect; no workflow, Gradle, dependency, UI, catalog, schema, or branch changes.
- **Required tests:** focused three regression cases; verify request values remain visible during request evaluation; verify shared-global values and DONTENUM descriptors survive success and timeout; verify same-source retry still returns persistent global values and source initialization state; then existing Build workflow's four Layer-1 groups on the resulting exact HEAD.
- **Risks/guardrails:** do not weaken request-time binding assertions; do not delete legitimate shared globals; do not change timeout/cancellation/mutex behavior, HTTP/TLS, sandbox policy or Rhino dependency; do not modify workflows or cancel existing CI. Layer 2/eight-category acceptance remains unauthorized.
- **Exit criteria:** all three focused regressions pass; Third-category App suite has zero failures/errors; all four Layer-1 groups pass on one exact SHA; second-layer jobs remain skipped.
- **Status:** REGISTERED AMENDMENT / ASSERTION CORRECTION NOT YET IMPLEMENTED / NOT VERIFIED.


## 2026-12-08 — R3-LAYER1-APP-AND-SEARCH-BAR-REPAIR-20261208-020 (registered)

- **Starting exact HEAD:** `455a62b90ad3872d338beb9487c6cf15be0f6e0a`; branch `integration/legado-upstream-runtime`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Trigger:** Build #5325 / run `47924353664`, exact SHA `455a62b90ad3872d338beb9487c6cf15be0f6e0a`. First three Layer-1 groups passed. Third-category App unit suite ran 601 tests and failed only `nonEnumerableSharedGlobalsSurviveRequestEvaluationAndTimeout` at `RhinoSourceScriptRuntimeTest.kt:3085`; compiler warning at the later string-literal line indicates the second descriptor expression is currently a standalone unused expression. All Layer-2 steps/jobs were skipped.
- **Rhino goal:** correct the missing Kotlin string-concatenation operator in the test's `persistentSnapshot` expression so both non-enumerable property descriptors are evaluated. Do not weaken assertions or change production Rhino code absent separate runtime evidence.
- **Search-bar goal (carry forward the earlier UI repair):** restore the agreed home-position choices `8/24/40dp` with `24dp` default and migration of unsupported legacy values; preserve adjustable search-bar heights `34/38/42/46dp` consistently on home and results; apply changed height live when returning from Layout settings; align the results-page back control and shared search field in one fixed `48dp` row while keeping the configured field height vertically centered. Preserve the shared Badcat search control and the existing search-state restoration/back-stack work from `BADCAT-SEARCH-DETAIL-BACKSTACK-20261208-001`.
- **Existing search-state context:** `SourceSearchActivity`/ `SearchScreenState` already persist query, content type, page, source position, results, failures and scroll; `SearchScreenStateTest` covers complete/incomplete round trips and malformed state. Keep these behaviors and run their tests in the App unit suite. The separately reported “second search returns to Home” symptom remains unattributed in the existing UI audit; do not add speculative task flags or claim that symptom fixed without source-backed reproduction.
- **Allowed paths:** `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`; `app/src/main/java/app/badcat/client/HomeSearchBarLayout.kt` (new); `app/src/test/kotlin/app/badcat/client/HomeSearchBarLayoutTest.kt` (new); `app/src/main/java/app/badcat/client/MainActivity.kt`; `app/src/main/java/app/badcat/client/LayoutSettingsActivity.kt`; `app/src/main/java/app/badcat/client/SourceSearchActivity.kt`; `app/src/main/java/app/badcat/client/BadcatSearchBarView.kt`; `docs/required/01-BADCAT-UI.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`; `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- **Risks/guardrails:** preserve current query/type/source/page/scroll restoration and standard Activity back stack; do not change source search/Legado runtime behavior; do not alter search source filtering, concurrency, pagination semantics or product UI hierarchy; do not regress home tap-to-open behavior; do not make home/result field heights inconsistent; do not modify workflows, Gradle/dependencies, branches, DB/schema, or cancel runs.
- **Focused tests:** `HomeSearchBarLayoutTest`; `SearchScreenStateTest`; `BadcatSourceHttpGatewayFactoryAjaxTest.nonEnumerableSharedGlobalsSurviveRequestEvaluationAndTimeout`; then verify the inherited-global and timeout/retry Rhino regressions.
- **CI/validation:** after focused tests, use only the existing Build workflow on the resulting exact HEAD for the four Layer-1 groups: contract tests, fixed-version Rhino dependency verification, restricted Rhino host/WebView bridge tests, and Third-category App unit tests. No APK, emulator, instrumentation, live-source, Layer-2 or eight-category acceptance. Do not change workflows or cancel any run.
- **Exit criteria:** the non-enumerable Rhino regression passes with both descriptors checked; search position/height normalization and live application are covered by tests/code-path review; search-results header is a 48dp row with vertically aligned controls; existing search-state tests pass; all four Layer-1 groups pass on the same exact SHA; Layer 2 remains skipped. Physical-device visual parity remains a separate unverified Layer-2 item.
- **Status:** REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED.


## 2026-12-08 — Task 011 real-source diagnostic Run #8 result and Task 012 verification amendment

### Exact evidence: ten-source search-only diagnostic

- **Workflow run:** Ten-source search timing diagnostic #8, run ID `47895793014`, job ID `146897864843`, exact workflow SHA `13e85e999f55435f697ddfd2611bd73070004344`, branch `integration/legado-upstream-runtime`, API 35 emulator.
- Exact source and pinned Legado revision checks passed. The instrumentation method `PublicLegadoSourcesEndToEndInstrumentedTest#recordsRealSearchPhaseTimingsForHistoricalTimeoutCohort` ran and its JUnit report records **1 test, 0 failures, 0 errors, 0 skipped** (test duration 958.065 seconds). Artifact ID `16096786066`, name `ten-source-search-timeout-diagnostic`, SHA-256 `b3faed507d4d62ff749f01e7acfe3e0b8911c402dd6718a34892bcb43ee2c8a9`.
- The workflow/job conclusion is **failure**, but not because the instrumentation assertion failed. The Gradle invocation completed with `BUILD SUCCESSFUL`; the JUnit log says `OK (1 test)`. The artifact's `exit-status.txt` contains `INSTRUMENTATION_EXIT=` with an empty value, and the final shell step reports `exit: Illegal number:`. The workflow runner executes the script lines in separate shell invocations, so the `test_exit=$?` assignment did not survive to the later `exit`. This is a workflow status-capture defect. Initial ADB-offline messages recovered; they were not the terminal failure.
- The report confirms the original cohort is **10 of the 80** corpus, not a new 10-source total: corpus SHA-256 `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`; 10 imported, 10 search attempts, 0 security-blocked.
- **Actual source results:** all 10 attempts stopped before HTTP transport: every source has `httpRequestCount=0`, `transportCallTimeMillis=-1`, and no HTTP status or failure code. Each records one Rhino evaluation and no parser phase/candidate count. Three are classified as diagnostic-stage timeouts (www.yodu.org: 64,473 ms request / 63,924 ms Rhino; www.yuedsk.com: 377,274 / 377,132 ms; www.wensang.net: 84,927 / 84,815 ms). Seven are `RULE_TIMEOUT` failures (www.lewenge.cc: 41,900 / 41,876 ms; www.xkushu.com: 38,508 / 38,495 ms; wap.imayitxt.com: 52,312 / 52,298 ms; www.wrlwx.com: 33,484 / 33,476 ms; www.gashuw.com: 28,722 / 28,717 ms; www.mayitxt.org: 36,053 / 36,014 ms; www.95dushu.net: 27,598 / 27,568 ms).
- These are **search-stage-only** results. No detail, TOC, content, pagination, login/Cookie or full source E2E stage ran. No conclusion is made about external site response behavior because no HTTP request was recorded.
- Run #8's SHA predates the primitive key/page fast-path implementation subsequently present in the current branch. It is therefore the pre-fast-path baseline, **not evidence that Task 012 failed** and not evidence that the current fast-path succeeds.

### Current exact-head / Layer-1 gate

- Current branch HEAD at registration: `2b2feaeef843f69215bd65de5cbece69a693cd69`.
- First-layer Build run `47931854011`, SHA `ad59f68c7562f1a1c953e9a258265f512735ded3`, completed successfully: contract tests, pinned Rhino dependency verification, restricted Rhino host/WebView bridge tests and Third-category App unit suite all succeeded; all second-layer steps/jobs were skipped. The current HEAD is one documentation-only commit after that SHA (`docs/required/03-LEGADO-RUNTIME.md` only), so this historical run is recorded as evidence but will not be represented as an exact-current-HEAD pass.
- The next implementation commit must trigger the existing Build workflow through a relevant App unit-test path. The dedicated search diagnostic must wait for the Build run on the **same exact SHA** and proceed only if its `first-layer-validation` job concludes success. No change to `android-build.yml` is authorized or needed.

### Scope amendment — exact-HEAD verification of Task 012 fast-path on the ten-source cohort

- **Existing task IDs retained:** `R3-REAL-SEARCH-PHASE-TELEMETRY-20261208-011` and `R3-URL-TEMPLATE-IDENTIFIER-FASTPATH-20261208-012`. This is an amendment to the existing sequence, not a new task or a change to the 80-source denominator.
- **User authorization:** the current instruction to continue real book-source validation and repair observed failures authorizes this narrow ten-source search-only recheck and fixes necessary for that stage. It does not authorize eight-category full acceptance or the full 80-source multi-stage campaign in this step.
- **Allowed paths for this amendment:** `app/src/test/kotlin/app/badcat/client/runtime/RhinoEmbeddedUrlScriptEvaluatorTest.kt`; `app/src/androidTest/kotlin/app/badcat/client/runtime/PublicLegadoSourcesEndToEndInstrumentedTest.kt`; `.github/workflows/search-timeout-diagnostic.yml`; this audit; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`. No production runtime change is presumed; only add one if the new exact-SHA evidence demonstrates a remaining defect and a separate narrow amendment is recorded first.
- **Required regression/diagnostic changes:** add a fail-closed regression for executable markers nested in the imported raw descriptor; for the known script-free ten-source cohort, collect all ten results and assert after the loop that no Rhino evaluation occurred and each attempted source reached at least one observed HTTP request. Keep the per-source report in the `finally` path so a failed assertion still preserves all ten records.
- **Workflow correction and gate:** keep the diagnostic limited to this one API 35 search-only instrumentation method. Make Gradle execution, exit-code capture, artifact collection and final exit happen in one shell process so the real Gradle status is preserved. Before emulator startup or any live request, poll the existing `android-build.yml` run for the same `GITHUB_SHA`; require the `first-layer-validation` job and overall run to conclude success. If no exact-SHA Build run appears or it fails, stop without live requests. Do not edit `android-build.yml`.
- **Validation order:** commit this amendment first; then commit the focused regression, instrumented assertion and dedicated-workflow correction together. That code/test commit must trigger the four-group Layer-1 Build and the diagnostic workflow on one exact SHA; the diagnostic waits for Layer 1. Inspect the exact run/job/step logs, JUnit, timing artifact and all ten source records before classifying failures.
- **Boundaries:** this cohort still covers only search, not explore/detail/TOC/content/pagination/login/Cookie. Keep the 80-source denominator and mark all other 70 sources and all unrun stages not tested. No APK delivery, API 28 matrix, broad second-layer/eight-category acceptance, import UI task, unrelated UI work, workflow changes outside the dedicated diagnostic, or CI cancellation.
- **Status:** AMENDMENT REGISTERED / IMPLEMENTATION NOT STARTED / NOT VERIFIED. The current 10-source baseline demonstrates a Rhino-before-HTTP bottleneck on SHA `13e85e999f55435f697ddfd2611bd73070004344`; the current fast-path still requires a fresh exact-SHA live-source result.


## Scope registration — additional timeout sources outside the ten-source diagnostic cohort (2026-12-08)

- **Task ID:** `R3-ADDITIONAL-PUBLIC-SOURCE-TIMEOUT-TRIAGE-20261208-025`
- **Starting exact HEAD:** `43c3be9eafe3968687c9f7d2934f55559cfdc1fc`; branch `integration/legado-upstream-runtime`; pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Parent scope:** `R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003` and the fixed 80-source campaign `R3-PUBLIC-SOURCE-CAMPAIGN-20261206-001`.
- **User clarification:** the ten-source CI diagnostic is not the complete timeout scope. Investigate other sources in the fixed 80-source corpus as well; never treat the ten-source cohort as the 80-source denominator.
- **Exact historical evidence inspected:** Android Build Run #5245 / ID `47722957967`, tested SHA `25acb8e4cd041b7838b197e79306543e6bc9f9fe`, API 35. Artifact `badcat-public-source-e2e-api35`, ID `16019800678`; extracted `report.json` identifies corpus SHA-256 `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`. The report records 80 imports, 80 search attempts, 5 full-chain passes, 54 Explore attempts (11 pass / 43 fail), and zero security blocks. This is historical diagnostic evidence, not a pass for current HEAD.
- **Actual stage-timeout count in that report:** 11 Search stages exceeded the campaign's 20-second `withTimeout`; 9 Explore stages exceeded its 15-second `withTimeout`. The 11 unique sources are:
  1. 有度轻说 — `www.yodu.org`
  2. 阅读库子 — `www.yuedsk.com`
  3. 文桑小说 — `www.wensang.net`
  4. 乐文阁网 — `www.lewenge.cc`
  5. 三五中文 — `www.xkushu.com`
  6. 蚂蚁阅读 — `wap.imayitxt.com`
  7. 双零电子 — `www.wrlwx.com`
  8. 歌书网吧 — `www.gashuw.com`
  9. **次元姬子 — `www.ciyuanji.com` (the additional source outside the ten-source diagnostic cohort)**
  10. 蚂蚁阅读 — `www.mayitxt.org`
  11. 九五书包 — `www.95dushu.net`
  The first ten listed above except 次元姬子 correspond to the existing ten-source diagnostic cohort; the 80-source report's additional timeout source is 次元姬子. Nine of the 11 also timed out in Explore; 三五中文 and 歌书网吧 only timed out in Search in this report.
- **Critical evidence limitation:** these `STAGE_TIMEOUT` records are emitted by the campaign harness at 20s/15s. The report has no per-request HTTP, response-decode, parser or Rhino timings for those stages. It therefore cannot establish that the external site itself timed out, nor distinguish request-template Rhino time from transport wait or parser work.
- **Historical `respondTime` is a separate signal:** 22 of the 80 descriptors have a stored `respondTime >= 60000` (篱笆文学、番薯小说、幻想小说、金庸小说、天涯知识、全本小说、八三中文、书法小说、过期杂志、商店小说、手机看书、求书帮吧、全本同人、爱尚小说、独步小说、爱下电子、爱写小说、独阅读网、笔尚小说、栀子欢波、铁血读书、天地中文). This field is historical source metadata, not a live measurement. In Run #5245 these 22 were instead observed with mixed outcomes including HTTP 403/404/400/502, TLS errors, a WebView DNS resolution error, invalid/unsupported rules, missing resources and empty search results. None of those outcomes may be relabeled as a timeout without new evidence.
- **Additional-source static trace — 次元姬子:** its search URL is `/search/{{key}}_0_0_0_0_0_{{page}}.html`; its first valid Explore category uses `/r_c_3_3_0_{{page}}.html`; it has no non-empty `jsLib`, `mainJs`, `loginCheckJs` or `coverDecodeJs`; `ruleExplore` is empty. Its unrelated `ruleBookInfo.intro` includes `{{'\\n'+'​'}}` alongside selector-rule templates. Current `RhinoEmbeddedUrlScriptEvaluator.isScriptFreePrimitiveTemplateSource()` scans all rule fields and disables the exact `key`/`page` primitive fast-path when any non-key/page template appears anywhere in the descriptor. Therefore this source's simple URL identifiers still take the full Rhino path on current HEAD. This is a concrete static control-flow finding and a plausible explanation for an additional pre-transport delay, **not yet a proven live timeout root cause**: Run #5245 predates the current fast-path and has no phase telemetry.
- **Broader static scan:** 18 descriptors have exact `key`/`page` URL templates but also unrelated embedded expressions elsewhere in their descriptors: 趣悦小说、番薯小说、天天书吧、八三中文、爱久久网、铅笔轻说、恩施轻语、过期杂志、图书迷子、无线电子、搜书小说、爱下电子、英文小说（www.yingyuxiaoshuo.com）、次元姬子、九怀小说、梧桐中文、安轻小说、潇湘书院. This is a fast-path eligibility review list, not a list of 18 proven timeouts; some expressions are ordinary Legado selector rules and some are executable JavaScript.
- **Current timeout layers rechecked:** the current search UI outer deadline is 60,000ms; the 80-source instrumentation harness still wraps Search in 20,000ms and other stages in 15,000ms; the Rhino runtime uses its own per-evaluation deadline (15s default / 30s hard maximum); the HTTP client defaults to a 60s whole-call timeout. These independent deadlines must not be conflated.
- **Pinned transport comparison:** the current `OkHttpSourceRequestClient` defaults are connect 20s / read 60s / write 30s / call 60s; pinned upstream `HttpHelper.kt` defaults are connect 15s / read 60s / write 15s / call 60s. This is a confirmed transport-default parity difference to review, but there is no evidence yet that it caused the 11 campaign stage timeouts.
- **Allowed files for this static triage checkpoint:** this audit and `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md` only. No production source, test, workflow, branch, dependency, importer, UI or source-corpus edits are authorized by this checkpoint.
- **Execution boundary:** no new live-source requests, Android instrumentation, CI/workflow trigger, APK build, Layer 2 acceptance or eight-category acceptance is included. Fresh phase attribution across additional sources is a Layer-2 real-source activity and requires its own explicit execution authorization. Existing CI runs must not be cancelled or altered.
- **Next investigation:** register a narrow follow-up for the #63 fast-path guard regression and compare URL-template evaluation against pinned AnalyzeUrl; separately decide whether a bounded phase-timing campaign should cover the additional timeout source and the remaining high-history-response descriptors. Keep the full denominator at 80 and report each unrun stage/source explicitly.
- **Status:** **STATIC INVESTIGATION RECORDED / ADDITIONAL SOURCE IDENTIFIED / ROOT CAUSE NOT YET PROVEN / NO CODE OR CI CHANGED**.


### Run #5242 cross-run comparison — additional timeout source confirmation (2026-12-08)

- Downloaded and inspected the API35 80-source report artifact from Run #5242 / ID `47703186137`, artifact ID `16009924380`, alongside Run #5245 / artifact ID `16019800678`. Both reports have the same 80-source corpus SHA-256 `f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb`.
- **Run #5242:** 10 Search `STAGE_TIMEOUT` records and 9 Explore `STAGE_TIMEOUT` records; 11 unique sources. The ten-source diagnostic cohort is present, plus **铅笔轻说 (`www.qxsw.cc`)**, whose Explore stage alone hit the 15-second campaign cap. Its Search stage separately failed after 7,708ms with `NETWORK` / `Chain validation failed`; that is a TLS certificate-chain failure, not a timeout.
- **Run #5245:** 11 Search `STAGE_TIMEOUT` records and 9 Explore `STAGE_TIMEOUT` records; 11 unique sources. The ten-source diagnostic cohort is present, plus **次元姬子 (`www.ciyuanji.com`)**, which timed out in both Search and Explore.
- **Cross-run union:** 12 unique source descriptors have at least one `STAGE_TIMEOUT` across these two historical 80-source reports: the original ten-source cohort, 铅笔轻说 and 次元姬子. These are historical harness-stage timeout observations only; neither report contains the phase timings needed to label them network, parser or Rhino timeouts. The two additional sources must not be silently folded into or omitted from the ten-source diagnostic cohort.
- **铅笔轻说 static trace:** `exploreUrl` is a static category URL (`/list/GA文库.html` for the first category) and contains no URL template expression; `ruleExplore` has no `bookList` rule. Once HTTP returns, the current search/explore parser should reject the missing Explore `bookList` immediately as unsupported, so the 15-second Explore stage timeout most likely occurs before parser completion. This is only a code-path inference; no per-request timing exists. Its search URL has exact `{{key}}`, but the descriptor also has unrelated `ruleBookInfo` selector templates and `ruleContent.content={{book.name}}`, which currently disable the primitive URL fast-path; its recorded Search failure was TLS chain validation, not a timeout.
- **次元姬子** remains the stronger fast-path candidate: the URL itself uses only `key/page`, but unrelated BookInfo templates cause the current full-descriptor guard to keep the URL expression on Rhino. Its Explore rule also lacks `bookList`, making the 15-second Explore timeout likely to occur before parsing if the response is not yet available.
- **Updated scope result:** include both additional sources in the investigation register; retain all 80 as the denominator and all 22 historical high-`respondTime` sources as a separate review list. Do not call all 12 current timeouts, since they are observations from two past exact-SHA campaigns.
- **Status:** CROSS-RUN HISTORICAL COMPARISON RECORDED / 12 UNIQUE STAGE-TIMEOUT SOURCES ACROSS TWO RUNS / CAUSAL PHASES UNATTRIBUTED / NO LIVE REQUEST OR CI STARTED.


### Existing ten-source timing artifact cross-check (2026-12-08)

- Downloaded and decoded the existing Run #8 artifact `ten-source-search-timeout-diagnostic`, artifact ID `16096786066`; workflow run ID `47895793014`, job ID `146897864843`, tested SHA `13e85e999f55435f697ddfd2611bd73070004344`. Its corpus hash matches the same 80-source corpus used by Runs #5242/#5245.
- The instrumentation JUnit result is 1 test / 0 failures / 0 errors / 0 skipped. The overall workflow job was marked failure because its shell wrote an empty `INSTRUMENTATION_EXIT=` and later executed `exit: Illegal number:`; Gradle itself reported BUILD SUCCESSFUL and the report artifact is present. Keep test conclusion and workflow conclusion distinct.
- All ten source attempts recorded **zero HTTP requests**, no HTTP status, no parser phase and exactly one Rhino evaluation per source. Three reached the 65-second diagnostic timeout (有度轻说, 阅读库子, 文桑小说); seven returned `RULE_TIMEOUT` (乐文阁网, 三五中文, 蚂蚁阅读 `wap.imayitxt.com`, 双零电子, 歌书网吧, 蚂蚁阅读 `mayitxt.org`, 九五书包). Each failed before transport; this is direct phase evidence for that historical ten-source run.
- This run's SHA predates the current key/page primitive fast-path. It is a pre-fast-path baseline only; it does not prove that the ten-source cohort still fails on current HEAD or that the fast-path succeeds.
- **Cross-run interpretation:** the ten-source baseline identifies a prior Rhino-before-HTTP bottleneck for the original cohort. 次元姬子 is a plausible recurrence candidate because its exact key/page URL identifiers are still ineligible for the current fast-path due unrelated BookInfo template content. 铅笔轻说's Explore-only timeout is different: its Explore URL is static and its Explore rule lacks `bookList`, so the existing data cannot attribute that timeout to URL Rhino evaluation.
- No new live request was sent; this was inspection of an already-uploaded artifact. Current exact-HEAD behavior remains unverified.


### Existing GitHub run state observed during this triage (2026-12-08)

- Branch ref was verified at `c9a97695dae923d609463314c1213697abf261d7` after the documentation-only `[skip ci]` commits.
- GitHub Actions currently lists Ten-source diagnostic Run #12 / ID `47947496846` as `in_progress`, targeting SHA `299d043716a2748cb64e08483d27b5987e958be8`; First-layer Build Run #5331 / ID `47947496988` is `success` on that same SHA.
- These runs target a different, older exact SHA than this triage documentation HEAD. They are not fresh 80-source evidence and cannot verify the current static fast-path hypothesis.
- No run was started, cancelled, modified or treated as a result of this triage. Documentation commits use `[skip ci]`; no new workflow execution was observed.


## 2026-12-08 — Timeout triage recorded; user pivot to complete Legado core

- The additional-source timeout findings are consolidated here: historical 80-source runs #5242 and #5245 share corpus SHA-256 f0dba6422190baf37ce3fe4a716cf79a14a650a8f98320e5c3abf0de27ba1dfb. Their cross-run union is 12 unique source descriptors with at least one historical campaign-stage timeout (the original ten-source cohort plus 铅笔轻说 and 次元姬子). These are harness-stage observations, not 12 proven current timeouts.
- The ten-source Run #8 artifact remains a pre-fast-path baseline: all ten attempts recorded zero HTTP requests, no parser phase, and one Rhino evaluation; 3 hit the 65s diagnostic cap and 7 returned RULE_TIMEOUT. Its instrumentation JUnit passed 1/1, while the workflow failed later because its shell exit-status variable was empty. Do not use it as current-HEAD evidence.
- 次元姬子 remains a plausible fast-path eligibility defect: simple key/page URL expansion is disabled by an unrelated BookInfo template elsewhere in the descriptor. 铅笔轻说 remains a separate likely pre-parser/transport-wait candidate; its recorded Search failure was TLS chain validation, not timeout, and its Explore rule has no bookList. Neither causal hypothesis has a fresh phase-timing reproduction.
- Historical respondTime >= 60s on 22 descriptors is source metadata, not a live timing result. The current-vs-pinned connect/write timeout default difference is real but has not been shown to cause the stage timeouts.
- **User direction (2026-12-08):** record these findings and pivot the active work to completing the pinned Legado core. Do not let the timeout triage narrow the main task to the original ten sources. Preserve the fixed 80-source denominator and historical evidence for later, correctly authorized verification.
- **Boundary:** no source/test/workflow/Gradle/dependency/UI/schema/branch changes, no CI trigger/cancellation, no new live-source requests, no Layer 2 or eight-category acceptance were performed as part of this record. The next active technical work is the Runtime-3.0 Stage-0 core-closure audit registered in the category-3 overview; Stage-1 implementation remains blocked until Stage-0 reaches an evidence-backed GO decision.


## 2026-12-09 — Runtime-3.0 Stage-0 continuation: AnalyzeUrl / HTTP / Cookie / batch-content closure

### Exact snapshot and source identities

- Badcat branch ref at review: `integration/legado-upstream-runtime`, HEAD `3ee3780edcb63f4a20f30c05393dfd9f9dc6f60c`. This ref is the current docs/package-provenance head; the inspected production source blobs below are unchanged host source blobs referenced by the current Runtime-3.0 audit. Pinned Legado remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- Badcat host blobs: `SourceRuntime.kt` `49aa8ef230c44796466243877a8b0c5d74a4a847`; `SourceRequestFactory.kt` `9e49630b7a008a749f0336eee8bcc9d7c904e7b7`; `SourceHttpGateway.kt` `688658236969810861f09ffdb67159d5fd61b66f`; `OkHttpSourceRequestClient.kt` `ef61720315f15e1a18ecca9eb4d1c81349f73f97`; `BadcatReadingEngineFactory.kt` `95111a13b6126af0cc19a78c1b5b04cfbc494e17`; `BadcatSourceHttpGatewayFactory.kt` `82dfc5fb781b6f4ebb3d7a43222ecec705004e04`; `SharedPreferencesSourceCookieJar.kt` `2f389d365128529813020b2bd81e242298c298a5`; `SourceLoginSession.kt` `cdc909fb145c0081381176b43163ac69469e5cfe`; `RhinoSourceScriptRuntime.kt` `bee968edaf6cb2659f405103da0a16d70a82941e`; `RhinoSafeSourceJavaExtensions.kt` `09e23b5ac3a7d4504886a0eef023970d669a322d`.
- Pinned upstream blobs: `AnalyzeUrl.kt` `d898c88dfd844d73f06d9396d0b46f39939f7e6c`; `OkHttpUtils.kt` `d918f0efbee7bd36394e1218ed608a5ffaa99fd6`; `AnalyzeUrlNetworkOptions.kt` `00011436d0494b5ad1ca51d2835f2553b897e3e2`; `ConcurrentRateLimiter.kt` `312ab0c8e0952a40d4f6997e898efe4e57f85d17`; `CookieStore.kt` `09720d79f7009db052c080b54fc5fa2805257b64`; `CookieManager.kt` `5d90e52d008f7b71540a402d3e6dec4d6e501dba`; `BatchContentContext.kt` `68cad877f048b171e4f0f6cf22b1e0dd1e6481f9`; `BookContent.kt` `cbc353920315db9810f57aec935faeaca5310a13`; `WebBook.kt` `d7a924c2d687bc99d6e25099cefacc9d920e1386`; `JsSourceBook.kt` `66d9878bed8671fe130d9c9c507608d89d393cf5`; `BookHelp.kt` `78e9e82b67145b835678c7aa1111eaf1631b77d2`.

### AnalyzeUrl option and production call-path findings

- Pinned `AnalyzeUrl.UrlOption` includes method, charset, headers, body, origin, retry, type, webView, webJs, timeout, followRedirects, dnsIp/resolveIp, js, bodyJs, serverID and webViewDelayTime. Its method mapping is deliberately narrow: POST -> POST, HEAD -> HEAD, every other value -> GET. Retry defaults to 0. URL-option `js` runs before request creation; `bodyJs` runs after the HTTP response; `webView/webJs/sourceRegex` route through BackstageWebView when the webView option is active. `type` selects byte-array behavior; `origin` and `serverID` are source-routing/WebDAV metadata, not ordinary request headers.
- Current `LegadoUrlResolver` preserves `js`, `bodyJs`, `webView`, `webJs`, delay, DNS and static request fields in `LegadoResolvedUrl`, and normalizes method/retry as above. It explicitly rejects `type` and `serverID`. The lower-level `SourceRequestFactory` copies only URL, method, headers, body, timeout, redirect, retry, charset and DNS into `SourceHttpRequest`; that request contract has no fields for `js`, `bodyJs`, `webView`, `webJs`, `sourceRegex`, `origin` or `serverID`.
- The ordinary rule path through `SourceHttpGateway.execute()` has separate URL-JS, body-JS and typed WebView stages. However both `BadcatSourceHttpGatewayFactory` and `BadcatReadingEngineFactory` wire nested Rhino `java.ajax` callbacks directly as resolver -> `SourceRequestFactory.create` -> request client, bypassing `SourceHttpGateway.execute()`. Consequently nested `java.ajax` URL options carrying `js`, `bodyJs` or `webView/webJs` can be silently omitted and sent as an ordinary transport request. This is a concrete production-path blocker: unsupported options must be executed at the correct stage or rejected before network dispatch; silent loss is not acceptable.
- The resolver's retry default is 0, but the reading-factory callbacks add method-specific retry/timeout policy in some `java.get` / `java.httpRequest` routes (for example GET/HEAD can be raised to at least one retry). These API-specific overrides must be compared with each pinned JsExtensions overload separately; the AnalyzeUrl UrlOption default alone is not sufficient evidence for all JS helper behavior.

### HTTP transport, retry, rate-limit and cancellation comparison

- Pinned `OkHttpUtils.newCallResponse(retry = 0)` retries completed HTTP responses only when they are neither successful nor 3xx; it closes each discarded response and does not implement an application-level IOException retry loop. The pinned shared `HttpHelper` client defaults are connect 15s, write 15s, read 60s and call 60s. URL-option timeout updates read timeout and derives a bounded whole-call timeout (minimum 60s, otherwise twice read timeout); it does not overwrite connect/write timeout. Pinned `AnalyzeUrlNetworkOptions` also supports target-host-scoped literal IPv4/IPv6 DNS overrides, rejects DNS+proxy combination, and controls both ordinary and SSL redirects.
- Host `OkHttpSourceRequestClient` defaults are connect 20s, read 60s, write 30s and call 60s. It retries selected transient HTTP status codes and selected I/O failures for GET/HEAD only, never TLS validation failures; this differs from the upstream wrapper's response-only retry boundary and all non-success/non-3xx response retry rule. Host URL-option timeout handling does preserve the read-timeout + derived-call-timeout distinction, and host DNS parsing is scoped to the target host. Host additionally blocks HTTPS-to-HTTP downgrade redirects as a security policy; that is an intentional host restriction requiring a typed blocked-redirect result and explicit compatibility documentation, not a parity claim.
- Pinned `ConcurrentRateLimiter` is source-keyed by `BaseSource.getKey()`, parses the source `concurrentRate` forms (N/M and interval syntax), waits with cancellable coroutine delay, and is applied by AnalyzeUrl request execution. Both normal-source and JS-source batch entrypoints reserve a batch slot, while nested AnalyzeUrl requests apply their own limiter. The inspected host `SourceHttpRequest` and production request composition do not carry source `concurrentRate` or a source-keyed limiter. A global search worker cap is a different resource limit and cannot substitute for upstream per-source rate semantics.
- Host transport cancellation is locally sound at the suspend boundary: `awaitResponse` uses `suspendCancellableCoroutine` and calls `okhttp3.Call.cancel()` when that coroutine is cancelled. The production Rhino callbacks, however, call those suspend clients through synchronous callbacks wrapped in independent `runBlocking(Dispatchers.IO)` blocks. The callback contract does not carry the active `SourceExecutionContext`, request Job/Call handle or operation identity from the enclosing Rhino evaluation. Therefore the transport's cancellation hook is not evidence that an outer search/rule timeout or user cancellation reliably cancels the nested synchronous Rhino HTTP operation. A single operation-scoped cancellation/identity bridge remains required.

### Cookie and session ownership comparison

- Pinned `CookieStore` partitions by `NetworkUtils.getSubDomain(url)`; persistent values use Room `CookieDao` plus `CacheManager` memory, session values are merged from `CookieManager` memory, and WebView CookieManager synchronization is explicit. Cookie parsing/merging, login-header Cookie side effects and enabled OkHttp cookie-jar behavior are connected to the same upstream store lifecycle.
- Host production uses `SharedPreferencesSourceCookieJar` with per-domain locks, a persistent SharedPreferences name/value map and a process-memory session map. It intentionally reconstructs host-only cookies with path `/` and does not retain original domain/path/secure/expiry attributes in the Legado name/value projection. The source login bridge separately merges login Cookie headers into that store, and the WebView host reads/writes it through callbacks. This is a useful partial adapter, not the pinned Room/CacheManager/Android CookieManager ownership graph or one transaction across HTTP, WebView, login and cleanup.
- Host storage also imposes bounded cookie counts/header/storage limits; those are defensible safety constraints but must have explicit failure/eviction semantics and regression coverage rather than being described as exact upstream storage parity.

### Batch-content lifecycle and hard blocker

- Pinned `BatchContentContext` owns live `BookSource`, `Book`, `List<BookChapter>`, coroutine context and per-chapter `ContentSaveToken` values captured at batch start. Chapter identity is `BookChapter.index`, not URL; URL resolution is allowed only for a unique match, while duplicate-URL chapters require the chapter object. Each callback applies the same content replacement rule and saves through `BookHelp.saveContent` under a lock; the context tracks saved indexes, closes in finally, and returns missing chapters for normal single-chapter fallback.
- Both normal-source `BookContent.analyzeContentBatch` and JS-source `JsSourceBook.getContentBatchAwait` create this context and save-token map. `WebBook.getContentBatchAwait` dispatches between them. `BookHelp.ContentSaveToken` fences writes by book URL, chapter index, folder and content version; a successful save also updates the existing content-file/metadata/event lifecycle.
- Current host `RhinoSafeSourceJavaExtensions.getBatchContext()` returns null and `cacheContent()` throws outside any active batch. The host `SourceRuntime`/script-evaluation contract has no typed batch context or live Book/BookChapter object contract; its reader services use DTO/string projections and a separate file content cache. This is a hard incompatibility, not a minor missing helper. Batch support cannot be implemented correctly until the authoritative Book/BookChapter owner, live object identity, save-token and cache transaction boundary are selected.

### Disposition and next gate

- This checkpoint closes a source-backed static comparison slice for AnalyzeUrl request options, HTTP retry/timeouts/rate limiting/cancellation, Cookie ownership and batch-content save lifecycle. It does not close all upstream API overloads, complete source models/serialization, JS receiver ABI, WebView/browser/verification Host Ports, dependency/resource/manifest/reflection/JNI/license closure, or every production caller.
- **Task 026 remains IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED.** No production source/test/fixture/Gradle/dependency/workflow/database/schema/UI changes were made. No Gradle build/test, CI, APK, live-source request, emulator or device validation was run.


### 2026-12-09 — Deduplication and rate-limit correction for the Stage-0 HTTP checkpoint

- **Deduplication:** the broad Cookie ownership, Book/BookChapter save-token and batch-context findings in the preceding HTTP checkpoint are already established in architecture audit §§24.414, 24.415, 24.419 and the older §24.52–§24.53 records. The 2026-12-09 pass is only a current-source-blob recheck and a direct nested-`java.ajax` call-path clarification; it does not create a second Cookie/batch gap item or replace those canonical records.
- **Correction to the rate-limit conclusion:** the host does have a partial source-keyed limiter. `ReadingEngine.BookSource.concurrentRate` exists; `RhinoSourceScriptRuntime.kt:501,670` injects `LegadoConcurrentRateLimiter.acquire(source.id, source.concurrentRate, skip)` into `RhinoSafeSourceJavaExtensions`; the helper calls it for Rhino `ajax/ajaxAll/ajaxTestAll/get/head/post/connect` paths. The implementation is `app/src/main/java/app/badcat/client/runtime/LegadoConcurrentRateLimiter.kt`, blob `5b839d1b08f40879b913e39d9f1ecf4de2052fa7`.
- **Actual remaining limiter gap:** ordinary production rule requests through `SourceHttpGateway.execute()` call `SourceRequestFactory.create()` and `SourceRequestClient.execute()` directly, with no limiter callback or source-rate admission in that path. The pinned `AnalyzeUrl.getStrResponseAwait/getResponseAwait` applies `ConcurrentRateLimiter(source)` to its requests, including ordinary search/detail/TOC/content URL execution. Thus host source limiting exists for selected Rhino Java helpers but is not integrated at the shared request/AnalyzeUrl boundary. In addition, host limiter waits with `Thread.sleep` and converts interruption to CancellationException; pinned coroutine callers wait with cancellable `delay`. Host initial parsing also falls back to `1/0` for malformed settings, while the pinned `updateConcurrentRate` and initial record construction have distinct parsing/update behavior. Do not describe the host limiter as wholly absent, nor as complete upstream parity.
- **Revised disposition:** retain §24.420's finding that `SourceHttpRequest` itself has no source-rate policy field and that the normal gateway path lacks admission; amend its broad wording to the partial-integration conclusion above. No source/test changes or validation were performed.

## 2026-12-09 — Runtime-3.0 Stage-0: exact source-level JS ABI spot map

### Exact source snapshot

- Pinned Legado SHA: `330e606c4d57e08adc056ff8ab7a4132c784da9a`; `JsExtensions.kt` blob `f6808edd2a0d312e8bd13649935dea444cb82581`; `BaseSource.kt` blob `9f5174d7ad6cb74a7e6b2d1f9260d90e3e8e6baa`; `AnalyzeUrl.kt` blob `d898c88dfd844d73f06d9396d0b46f39939f7e6c`.
- Badcat branch `integration/legado-upstream-runtime`; `RhinoSafeSourceJavaExtensions.kt` blob `09e23b5ac3a7d4504886a0eef023970d669a322d`; `SourceLoginSession.kt` blob `cdc909fb145c0081381176b43163ac69469e5cfe`; `RhinoSourceScriptRuntime.kt` blob `bee968edaf6cb2659f405103da0a16d70a82941e`; `LegadoConcurrentRateLimiter.kt` blob `5b839d1b08f40879b913e39d9f1ecf4de2052fa7`.
- This is Kotlin source-signature and production-wiring evidence, not compiled JVM descriptor inspection or Rhino runtime overload-resolution evidence.

### Targeted signature / return-object matrix

| Surface | Pinned declaration | Current host JS facade | Confirmed delta |
|---|---|---|---|
| `getSource()` | `JsExtensions.kt:127`: `BaseSource?` | `RhinoSafeSourceJavaExtensions.kt:267`: `Map<String, Any?>` snapshot | Live source receiver replaced by a detached map; type, identity and methods differ. |
| `getTag()` | `JsExtensions.kt:128`: `String?`; BaseSource overrides as non-null `String` | `RhinoSafeSourceJavaExtensions.kt:265`: `String` | The base nullable contract is not retained for receiver contexts without a source. |
| `getBatchContext()` / `cacheContent()` | `JsExtensions.kt:135,149`: `BatchContentContext?`; `(Any?, String) -> Boolean` | Host lines 250,257: `Any? = null`; same apparent parameter/result shape but `cacheContent` always throws | Name/shape similarity does not provide batch identity or write semantics. |
| `ajax()` | `JsExtensions.kt:176,180`: `(Any) -> String?`, `(Any, Long?) -> String?` | Host lines 1323–1329: `(String) -> String?`, `(Any?) -> String?`, `(Any?, Long?) -> String?` | Host adds a String overload and widens nullability; effective Rhino overload selection is unverified. |
| `ajaxAll()` | `JsExtensions.kt:200,203`: `(Array<String>) -> Array<StrResponse>`, `(Array<String>, Boolean) -> Array<StrResponse>` | Host lines 1008–1009: `(Any?, Boolean = false) -> Array<RhinoSourceHttpResponse>` with `@JvmOverloads` | Input and result object types differ; host uses a bounded dynamic collection adapter rather than the pinned Array/StrResponse declaration. |
| `ajaxTestAll()` | `JsExtensions.kt:219,222`: `(Array<String>, Int) -> Array<StrResponse>`, plus explicit Boolean overload | Host lines 1040–1041: `(Any?, Int, Boolean = false) -> Array<RhinoSourceHttpResponse>` with `@JvmOverloads` | Input/result types and overload/default surface differ. |
| `get(url, headers, timeout)` | `JsExtensions.kt:575,579`: returns Jsoup `Connection.Response`; timeout is nullable `Int` | Host lines 949–956: returns `RhinoSourceHttpResponse` | Host response is a read-only shadow facade, not the native Jsoup Response type. It exposes selected body/code/header/parse methods but not the complete Jsoup response/request/cookie/connection object graph. |
| `timeFormat()` | `JsExtensions.kt:747`: `(Long) -> String` | Host lines 1204–1207: `(Number) -> String` and `(String) -> String` | Host adds String and widens numeric input; coercion/overload behavior requires Rhino fixtures. |
| `timeFormatUTC()` | `JsExtensions.kt:735`: `(Long, String, Int) -> String?` | Host lines 1211–1218: Number and String timestamp overloads | Source-level overload set differs; the millisecond offset comment is retained, but Rhino selection is not verified. |
| `openVideoPlayer()` | `JsExtensions.kt:378,389`: two overloads, 2- and 3-argument | No corresponding method on `RhinoSafeSourceJavaExtensions` | A separate Android video host does not make this JS `java` method available; see the existing Host Port caller audit §24.418. |

### BaseSource receiver methods: source bridge versus facade

- Pinned `BaseSource.kt:112–197,228–259,331–434` provides Login UI v2 evaluation, login script/form checks, `login()`, dynamic `getHeaderMap()`, login header/info read/write/remove, source variable/KV, refreshExplore/refreshJSLib, putConcurrent and evalJS. The same live BaseSource object is the source receiver and inherits JsExtensions.
- Host `RhinoSourceLoginExtensions` is a separate narrow class (`SourceLoginSession.kt:155–265`). It exposes selected login/header/info/key-value methods and a `login()` callback, but not the full BaseSource method/receiver contract. Header resolution, refresh events, source cache invalidation and JS execution are split into other runtime callbacks/services; those are adapters, not proof that `source` itself has the upstream methods.
- Host `RhinoSourceHttpResponse` (`RhinoSafeSourceJavaExtensions.kt:2342–2365`) wraps `SourceHttpResponse` and offers a selected read-only surface. It is not pinned `StrResponse` or Jsoup `Connection.Response`; return-object method names alone do not establish native type identity, mutation, nested `raw()` behavior or reflection compatibility.

### Classification and remaining exact-ABI work

- **Confirmed source facts:** the listed Kotlin declarations and host facade signatures differ as recorded; production `scope.java` is the host facade and `scope.source` is the separate login facade.
- **Static inference:** imported scripts that depend on BaseSource/AnalyzeRule/AnalyzeUrl receiver identity, Jsoup Response or StrResponse object methods, nullable source state, or the pinned overload set can observe these differences.
- **Not established:** actual Rhino overload dispatch for JavaScript Number/String/Array/undefined/null values; generated JVM descriptors after compiler annotations/default bridges; reflection-visible inherited interface methods; exact StrResponse/Jsoup Response behavior under scripts.
- This targeted map addresses the overload deltas explicitly left open by §24.415. It does not replace the complete 123-name inherited inventory, AnalyzeRule/AnalyzeUrl/NativeBaseSource own-method inventory, WebJsExtensions async ABI, full response/DOM object graph, or all public JsEncodeUtils overloads. Continue by deduplicating prior ABI inventories and filling only unclassified signatures/callers.
- **Disposition:** static source audit only; Task 026 remains IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED. No source/test/fixture/Gradle/dependency/workflow/database/schema/UI edits or build/test/CI/APK/live-source/device execution.


## 2026-12-09 — Runtime-3.0 Stage-0: JsEncodeUtils inherited surface signature closure

- **Pinned source:** `app/src/main/java/io/legado/app/help/JsEncodeUtils.kt`, blob `c75b61650db2abdd64a09d2bd8340ef14c2947b3`, at fixed Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- **Host source:** `app/src/main/java/app/badcat/client/runtime/RhinoSafeSourceJavaExtensions.kt`, blob `09e23b5ac3a7d4504886a0eef023970d669a322d`, on `integration/legado-upstream-runtime`.
- Source parser inventory: pinned `JsEncodeUtils` declares 30 Kotlin function declarations across 27 unique names. All 30 declarations have a corresponding public Kotlin method in the host `java` facade with the same parameter type order/arity, nullable return shape and nominal return type. The four `createSymmetricCrypto` overloads are all present. Covered names: `md5Encode`, `md5Encode16`, `createSymmetricCrypto`, `createAsymmetricCrypto`, `createSign`, the AES decode/encode and Base64 variants, the DES decode/encode variants, the Triple-DES variants, `digestHex`, `digestBase64Str`, `HMacHex` and `HMacBase64`.
- Parameter identifier names and formatting differ in some declarations but do not change the source-level parameter types. This is positive signature evidence for this inherited utility subset; it does not prove that the host class implements the upstream interface, that generated JVM descriptors/annotations are identical, or that all crypto outputs/errors match.
- Host `createSymmetricCrypto` constructs `RhinoBoundedSymmetricCryptoAndroid` (declared through the upstream `SymmetricCrypto` return type) rather than directly constructing the upstream `SymmetricCryptoAndroid`. The host wrapper intentionally applies input/output bounds. This is a deliberate safety adaptation whose boundary/error behavior requires focused differential contract tests; signature equality is not semantic parity.
- **Deduplication:** this supplements the inherited-surface name/overload inventory in §24.415 with a source-level signature check for the 27-name `JsEncodeUtils` subset. It does not repeat the already recorded JsExtensions/BaseSource missing-name inventory and does not close the remaining AnalyzeRule/AnalyzeUrl/WebJsExtensions/DOM/Response ABI.
- **Disposition:** static source inspection only. No production/test/fixture/Gradle/dependency/workflow change and no build/test/CI/APK/device/live-source execution. Task 026 remains IN PROGRESS; Stage-0 NOT ACCEPTED; Stage-1 NO-GO; full pinned Legado compatibility NOT ESTABLISHED.
