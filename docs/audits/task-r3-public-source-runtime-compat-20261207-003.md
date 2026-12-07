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
