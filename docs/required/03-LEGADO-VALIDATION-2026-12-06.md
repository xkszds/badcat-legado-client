# 第三类完整验证任务注册（2026-12-06）

- Task ID: `R3-VALIDATION-COMPREHENSIVE-20261206-001`
- Status: REGISTERED / EXECUTION STARTED; no result is assumed before exact-HEAD evidence.
- Branch: `integration/legado-upstream-runtime` only. Never write to `main`.
- Pinned upstream: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- User direction: validate **all applicable requirements**, not only the former three WebView checks; perform broad, multi-source validation.

## Scope

1. **Static/API/ABI:** inventory pinned upstream source-facing declarations, overloads, return/null semantics, bridge signatures, runtime dependency closure and exact artifact hashes.
2. **Models/data:** BookSource, Book, BookChapter, all rule models, import/export, null/default/unknown-field round trips, identity, persistence and migration contracts.
3. **Rules/content:** CSS, XPath, JSONPath, regex, JS, chained selectors, variables, replacement, URL resolution, pagination, multi-page content and errors, compared against pinned fixtures.
4. **Rhino/WebView/lifecycle:** script scope, jsLib/mainJs, time/resource limits, bridge capability, preload, redirects, cookies, headers, login/browser callbacks, teardown and source isolation.
5. **HTTP/session:** GET/POST/HEAD, dynamic headers, explicit Cookie, CookieJar, redirects, status/body/error, charset, timeout/cancellation, TLS policy and source/domain isolation.
6. **Business flow:** import -> search/explore -> detail -> TOC -> chapter content -> next/multi-page content -> cache/reopen. Include chapter index identity, duplicate URLs, batch context, invalidation and restart behavior.
7. **Android integration:** full applicable unit/contract/instrumentation tests; API 28 minimum compatibility and current supported API instrumentation; WebView provider, CookieManager, app install/launch and data-preserving upgrade checks where device/emulator facilities exist.
8. **Build/release:** exact pinned submodule, full relevant Gradle tests, Debug APK, DEX/runtime class presence, manifest/minSdk, artifact hashes and test report inspection.
9. **Large real-source campaign:** build a broad and diverse corpus from legally/publicly accessible BookSource descriptors. Stratify by GET/POST, CSS/XPath/JSONPath/regex/JS, static/dynamic headers, charset, pagination, login/cookie and multi-page content. Record each source's sanitized descriptor identity/hash, rule shape, attempted stage, result and failure classification. Prefer real in-app Legado runtime execution for end-to-end claims. External Python/site probes are only endpoint/rule-shape diagnostics and MUST NOT be reported as app-runtime E2E. Distinguish engine defects from site 403/404/429/5xx, TLS, DNS and timeout failures. Do not expose credentials, private cookies or signing secrets.

## Execution order and acceptance

- Establish the current branch HEAD and pinned upstream SHA before each run.
- Run all existing relevant test suites and Android instrumentation, not just the former WebView-focused three checks.
- Run a large, repeatable source campaign; report attempted/pass/fail/blocked counts and stage-specific reasons. A 4-source smoke or a 235-entry descriptor file with only 4 candidates executed is not a large-source pass.
- Add tests for any reproducible normal-use engine defect, then rerun affected tests and broad suites on the new exact HEAD.
- Inspect job steps, JUnit XML, emulator diagnostics, APK and source reports. A cancelled, skipped, best-effort-only or stale-SHA run is not a pass.
- No final compatibility/release acceptance until all blocking contracts and required real-source/device gates pass. Preserve the original Badcat APK and user data.

## Initial evidence / known limitations

- The branch's `.github/workflows/android-build.yml` currently runs the broad third-category app unit profile, API 28 CookieManager/WebView instrumentation, API 35 WebView instrumentation, APK/DEX checks, and two real-source Python endpoint-reading smoke scripts. The workflow push filter currently excludes this integration branch; the validation start must make this branch executable.
- Those Python smoke scripts manually fetch/parse websites; they do not execute the app's Legado runtime. They are endpoint/rule-shape evidence only.
- Historical main-branch run #4162 (Run ID `46649875314`, SHA `26bb1ce0a5f9ff23289271994913d5c13fc06675`) is cancelled and is not evidence for this branch. Its 235-source corpus step was cancelled; an earlier successful corpus attempt executed only 4 candidates and passed 1/4. Neither counts as broad-source acceptance.
- No exact-current-HEAD validation result is recorded at registration time.

## Current phase result

Execution has not yet produced a new run result. This registration authorizes the comprehensive validation scope and the workflow enablement needed to start it. Status remains IN PROGRESS / NOT ACCEPTED.


## Repair subtask — first exact-HEAD contract gate failures (2026-12-06)

- Task ID: `R3-CONTRACT-FAILURES-20261206-001`
- Registered from starting HEAD: `2c3fb404ba562cd1d25665afd4e145cc2c0c907f`.
- Allowed files: `integration-contract/src/test/kotlin/app/badcat/engine/CssChapterContentParserTest.kt`, `integration-contract/src/test/kotlin/app/badcat/engine/OkHttpSourceRequestClientTest.kt`, and only if protocol behavior requires it `integration-contract/src/main/kotlin/app/badcat/engine/OkHttpSourceRequestClient.kt`; this checklist for registration/results. No UI, database, TLS-policy or unrelated runtime refactor.
- Pinned source evidence: `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`, `app/src/main/java/io/legado/app/help/http/HttpHelper.kt` configures readTimeout=60s and callTimeout=60s. Therefore production 60s read timeout is upstream-aligned; correct the stale 45s test expectation, do not weaken production timeout.
- Failure 1 risk/callers: the parser invokes `SourceScriptRuntime.putString/getString` for `@put/@get`; default interface methods intentionally fail closed. The regression fixture must provide a source-scoped key/value implementation and assert book/chapter bindings still reach all script stages. Production `RhinoSourceScriptRuntime` already delegates to its source-scoped key/value store; do not add a duplicate production shim.
- Failure 2 risk/callers: OkHttp can expose a non-null empty ResponseBody for protocol responses that have no entity. Define `bodyPresent` by HTTP semantics: false for HEAD, 1xx, 204, 205 and 304; true for a normal 200 with Content-Length: 0. Preserve body text/bytes and status handling.
- Tests: focused parser context/@put persistence test; local-server protocol matrix for 204/205/304/HEAD and 200-empty; timeout contract asserts the pinned 60s read default plus existing connect/write/call settings. Then run `:integration-contract:test`, full workflow on the new exact HEAD, and inspect JUnit, jobs and artifacts.
- Acceptance: all three initial failures resolved for the correct reason; no test disabled/ignored, no fail-open behavior, no fabricated source E2E; exact branch HEAD and new CI run recorded. Any newly exposed normal-use blocker is registered before expanding scope.
- Initial investigation: 517/520 contract tests passed on Run #5141; the three failures are the above test-fixture/protocol-semantics/stale-expectation cases. Run #5141 exact SHA is `2c3fb404ba562cd1d25665afd4e145cc2c0c907f`; no Android instrumentation, APK or real-source E2E was reached because the contract gate stopped the job.


### Repair subtask implementation snapshot (2026-12-06)

- Starting point was registered before code changes at `2c3fb404ba562cd1d25665afd4e145cc2c0c907f`.
- Implemented on the same integration branch:
  - `CssChapterContentParserTest.kt`: the script-runtime test fake now implements source-keyed `putString/getString`, matching the actual `SourceScriptRuntime` contract instead of inheriting its intentional fail-closed defaults. Production `RhinoSourceScriptRuntime` already persists source variables through `SourceScriptKeyValueStore`; no production script-runtime change was needed.
  - `OkHttpSourceRequestClient.kt`: `bodyPresent` is now false for HEAD, informational, 204, 205 and 304 responses even if OkHttp returns an empty non-null ResponseBody; normal 200 with Content-Length: 0 remains present.
  - `OkHttpSourceRequestClientTest.kt`: expanded the local HTTP fixture to cover 204/205/304/HEAD and 200-empty separately. Corrected the default read-timeout assertion from 45s to 60s after reading the exact pinned upstream `HttpHelper.kt` at the fixed SHA; upstream sets `readTimeout(60, SECONDS)` and `callTimeout(60, SECONDS)`. Production 60s behavior was retained.
- Commits created in order: `b99b0dba365a32c53c74fcbde856ee03e35315d0` (registration), `ff698f270e379ba50471f27bb6aa9dcc4f8addac` (script fixture), `10685ce65880db8e33d497de5698109be21ee40e` (HTTP tests/timeout contract), `f8adf3d0c3e1dd8bead4ff6afbb8e88e1b960e0b` (transport semantics), `341ab6678c94424f57a40bb3cc2381ee10484981` (HTTP fixture CRLF correction).
- Diff review against the registered starting HEAD confirms only this task registration and the three allowlisted source/test files changed. Branch HEAD verified as `341ab6678c94424f57a40bb3cc2381ee10484981`.
- Test execution is still pending at this snapshot; source edits are not yet counted as passing. The next workflow run must validate this exact HEAD (or a later checklist-only child commit) and provide JUnit/job/artifact evidence.


## Run #5147 findings and next blocker (2026-12-06)

- Run #5147 / ID `47588080020` validated exact SHA `c3ad760eb64f05b98508e2ca49e9c362b5edc367`; final conclusion: failure.
- Positive gates: pinned upstream verification, `:integration-contract:test`, authentic Legado runtime model contract tests, JS API inventory, source dependency closure, pinned Rhino artifact verification, RuleAnalyzer Android runtime classpath, and G2d stage-1 source manifest/compiler probe all completed successfully.
- Blocking gate: Third-category app unit suite and every later Android/WebView/APK job failed because `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt:544` did not compile: `No value passed for parameter 'p1'`. The repeated error was the same `ScriptBindings`/Rhino `ScriptableObject.get` operator misuse in the WebView header scope lookup; instrumentation did not reach its assertions and APK was not assembled.
- Corrective change committed as `d3db49a2a2bf9ce8a39cb7972f0593b02ebc5c82`: use `ScriptableObject.getProperty(scope, ...)` for the four Java/source/cache/cookie lookups passed to `createSourceWebViewHeaderScope`. This preserves the runtime values and avoids invoking the two-argument Rhino Scriptable getter as Kotlin indexing.
- Run #5147 did **not** produce a Debug APK, device-level WebView/CookieManager evidence, or real-source in-app E2E. The source smoke steps were skipped because APK build was blocked.
- Next: run full workflow on the post-fix exact HEAD. If app unit suite passes, proceed to API 28/35 instrumentation and APK/DEX gates. Keep the large real-source in-app campaign outstanding; current Python endpoint probes do not satisfy it.


## Run #5149 result — app compilation blocker (2026-12-06)

- Run #5149 / Run ID `47589560462` executed against exact branch HEAD `e0eaa9d5b3fcf277960330685020fad452c4be56`; final conclusion: FAILURE.
- Positive gates: checkout and exact pinned upstream SHA verification succeeded; `:integration-contract:test`, authentic Legado runtime model contracts, JS API inventory, source dependency closure, pinned Rhino artifact, RuleAnalyzer Android runtime classpath, G2d stage-1 source manifest/compiler probe, and Maven 429 retry classification completed successfully.
- Blocking task: `:app:compileDebugKotlin` failed. The compiler reported:
  - `SourceBrowserDialogHost.kt`: missing import for existing runtime `SourceWebViewCookieJar`; invalid escaped CR/LF character literals in header validation.
  - `BadcatReadingEngineFactory.kt`: two `sourceAjaxResponseBody` nullable String results supplied to callbacks requiring non-null String.
  - `RhinoSafeSourceJavaExtensions.kt`: `io.legado.app.constant.EventBus` and `io.legado.app.utils.postEvent` are not present on this app's selected pinned-runtime compile classpath; do not paper over by silently disabling refresh callbacks. Replace with an explicit Badcat-owned host event adapter or another supported integration and test the three refresh actions.
  - `RhinoSourceScriptRuntime.kt`: `ScriptBindings` is a Rhino ScriptableObject; its remaining `scope["name"]` reads compile as incompatible two-argument Rhino getters. Use the explicit Scriptable property API for all reads while preserving the existing binding writes and null/undefined semantics.
- API 28 CookieManager, API 28 RuleAnalyzer, API 35 WebView/RuleAnalyzer, compiled host bridge ABI, APK assembly/DEX, and live source steps did not reach valid execution. Later steps marked failed were blocked by compilation, not evidence that the emulator assertions themselves failed. APK and live-source artifacts were not produced.
- `SourceWebViewCookieJar` already exists in `app/src/main/java/app/badcat/client/runtime/SourceWebViewCookieHeader.kt`; this is an import/integration omission, not a missing implementation.
- Next repair scope: correct the compile issues above, add/adjust focused unit tests for response-body null semantics and refresh-event dispatch, then rerun the comprehensive workflow on the new exact HEAD. Do not claim Android, APK or source-campaign acceptance until those gates actually execute and pass.
- Current acceptance remains IN PROGRESS / NOT ACCEPTED. The real-source campaign remains outstanding; existing Python endpoint smoke scripts are not app-runtime E2E.


## Run #5156 result — dependency-resolution blocker (2026-12-06)

- Run #5156 / Run ID `47591008166` checked out exact branch HEAD `e82789d7b36dedbcb072c3a135f632ac89d22a7b` and verified the pinned upstream Legado SHA `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- It failed during Gradle project configuration, before any contract test or Kotlin compilation: root `build.gradle.kts:1` could not resolve plugin marker `org.jetbrains.kotlin.plugin.parcelize:org.jetbrains.kotlin.plugin.parcelize.gradle.plugin:2.4.20` from Google, Maven Central or Gradle Plugin Portal.
- Therefore this run gives no evidence about the preceding source fixes, app unit tests, API 28/35 instrumentation, host bridge ABI, APK/DEX or source reading. The later upload steps had no outputs because Gradle configuration stopped the workflow.
- The workflow's existing Parcelize endpoint diagnostic was placed after the failing Gradle command without `if: always()`; it was skipped and did not diagnose the cause. Corrected the workflow so the diagnostic always runs and now probes both plugin-marker POM endpoints and the Parcelize runtime artifact endpoints.
- Public Gradle Plugin Portal metadata lists Kotlin Parcelize plugin 2.4.20, so do not downgrade or arbitrarily change Kotlin versions on the basis of this one resolution failure. Next exact-HEAD run must collect direct endpoint HTTP status and artifact integrity evidence; distinguish repository/network outage from a missing or invalid artifact.
- Source repairs at HEAD `e82789d7b36dedbcb072c3a135f632ac89d22a7b` remain unvalidated until Gradle configuration succeeds and the app compile/tests execute.
- Acceptance remains IN PROGRESS / NOT ACCEPTED.


## Run #5156 result and Gradle plugin resolution repair — 2026-12-06

- Run #5156 / Run ID `47591008166` used exact SHA `e82789d7b36dedbcb072c3a135f632ac89d22a7b`; failed during Gradle configuration before any Kotlin source compilation.
- Root cause from runner log: Gradle could not resolve plugin marker `org.jetbrains.kotlin.plugin.parcelize:org.jetbrains.kotlin.plugin.parcelize.gradle.plugin:2.4.20` from Google, Maven Central, or Plugin Portal. The job's contract test step therefore never started; app tests, API 28/35 instrumentation, APK/DEX and live-source steps were skipped. These are infrastructure/dependency-resolution blockers, not source-code test failures.
- External plugin registry confirms Kotlin Parcelize 2.4.20 is a published release (Gradle Plugin Portal and Maven Central), so the next diagnostic/fix is to bypass marker metadata and resolve the plugin implementation directly from the already pinned `org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20`.
- Applied in `settings.gradle.kts` via pluginManagement resolutionStrategy for only `org.jetbrains.kotlin.plugin.parcelize`; exact branch commit: `407b9a64ab3fbe237a190d709e5cc9abbaf385f4`.
- A subsequent workflow run must verify this mapping resolves successfully before judging source compilation. If it still fails, capture Gradle `--info`/repository response diagnostics and fix the actual repository transport/metadata issue rather than changing Kotlin versions speculatively.
- Code repairs in commits `b02b64a`, `1fe102a`, `f04f388`, `ce5cacd`, `7fa3b46`, and `e82789d` are not yet compiler-validated because the run stopped at plugin resolution.
- The package-scoped refresh broadcasts are currently dispatch-only; no receiver/consumer has yet been validated. Do not claim book-info/TOC/content refresh integration complete until a host receiver routes these actions into the corresponding UI refresh operations and tests cover the dispatch-to-consumer path.
- Overall compatibility remains IN PROGRESS / NOT ACCEPTED.


## Run #5160 result and WebView run-scope unit-test repair — 2026-12-06

- Run #5160 / Run ID `47591322879` ran exact SHA `9f48b74f948e15be1cdb9b7b753cf4ca6b38aa1f`; Parcelize plugin resolution repair worked.
- Passed: contract unit tests; authentic Legado runtime model contract tests; pinned JS API inventory; pinned source dependency closure; pinned Rhino artifact and RuleAnalyzer Android runtime classpath; G2d stage-1 source manifest/compiler probe; transient Maven 429 classification; compiled host Rhino surface inventory; API 28 CookieManager/WebView provider/RuleAnalyzer instrumentation; API 35 WebView provider/RuleAnalyzer instrumentation; debug APK assembly; pinned RuleAnalyzer class-definition verification in APK DEX.
- The debug APK was generated and uploaded. API 28 and API 35 instrumentation steps both completed successfully.
- The app's Third-category Runtime unit-suite step failed at test-source compilation, not production-source compilation. Exact diagnostics in `SourceBrowserJavascriptBridgeTest.kt` around line 966: missing required `bookJson` and `chapterJson`, and obsolete named argument `result`.
- Root cause: test still targeted an earlier `createWebViewRunScope` signature. Current pinned AnalyzeRule/WebJsExtensions behavior takes `content` as `src` and initializes `result` to null; the old test expected `result = "current result"`. Updated the test to pass `content`, `bookJson = null`, `chapterJson = null`, and assert the current `src` and null-result contract.
- Fix commit: `241e4ed98dc15d2e68d03a3687fcf5b630325c22`. Await a new exact-HEAD CI run to validate all unit tests; this test-only fix has not yet been verified.
- Public imported-source end-to-end smoke steps were skipped in #5160. Passing API 28/35 WebView instrumentation is not a substitute for real Legado search/detail/TOC/content/page-turn/cache flows against a large source corpus. Large-scale real source validation remains outstanding.
- The refresh callbacks currently emit package-scoped broadcasts but no verified receiver-to-UI refresh path exists yet; do not mark refresh-book-info/TOC/content integration complete until consumers and dispatch tests are implemented.
- Overall compatibility remains IN PROGRESS / NOT ACCEPTED.


## Run #5162 result and app unit-test API alignment — 2026-12-06

- Run #5162 / Run ID 47592925298 checked out exact HEAD 4d61e49bf259452068d323cd9b247a3776ea3be1; pinned upstream Legado SHA check passed.
- Passed on that exact SHA: :legado-runtime:testDebugUnitTest, integration contract tests, authentic Legado model contracts, JS API inventory, pinned dependency closure, Rhino artifact integrity, RuleAnalyzer Android runtime classpath, G2d stage-1 authentic source probe, API 28 instrumentation (11 tests, 0 failures/errors/skips), API 35 instrumentation (6 tests, 0 failures/errors/skips), Debug APK assembly and RuleAnalyzer DEX class-definition verification.
- Debug APK SHA-256: 82c57dfa75272ac64357f8088bfef501166daffbdd14a112d95e55900ac09e66. Diagnostic build only, not a release acceptance artifact.
- Blocking failure: :app:compileDebugUnitTestKotlin failed before app unit tests could execute. Compiler diagnostics identify stale test calls and syntax:
  - RhinoSafeSourceJavaExtensionsCompatTest: nullable ajax/response body assertions and toArray() JSON index string incorrectly treated as an object with size.
  - RhinoSourceScriptRuntimeTest: stale BookSource constructor property names.
  - SourceBrowserJavascriptBridgeTest: escaped JSON literal syntax, a local java variable shadowing java.net.URL, stale host open callback parameter, and calls to suspend createWebViewRunScope without coroutine context/required AnalyzeRule inputs.
- Four imported-source live smoke steps were skipped; no large in-app source campaign was run. They remain outstanding and are not covered by passing instrumentation or APK build.
- Repair subtask registered: R3-APP-UNIT-TEST-ALIGN-20261206-001; starting HEAD 4d61e49bf259452068d323cd9b247a3776ea3be1. Allowed files: the three app test files listed above plus this validation record and the third-category overview. No production runtime, TLS policy, UI implementation or data layer changes in this subtask.
- Applied test-only corrections: preserve null assertions using orEmpty() so null still fails expected-content assertions; assert the facade toArray() JSON index representation ([0]); use current BookSource id/name/baseUrl contract; import URL to avoid local java identifier collision; use raw JSON/Kotlin triple-quoted strings; match current typed host open signature; invoke WebView scope creation in runBlocking with all required AnalyzeRule fields.
- Status: fixes authored but not yet validated. Next gate is app unit-test compilation and execution on a new exact HEAD, then full workflow. Compatibility remains IN PROGRESS / NOT ACCEPTED.


- Follow-up source review before #5163 validation: an over-broad test-file line rewrite also touched a separate `SourceHttpResponse` fixture and duplicated the `window.close` assertion. Corrected immediately in the next commit; #5163 is superseded by the corrected exact HEAD and must not be used as validation evidence.


## Run #5164 result and 15-test failure triage — 2026-12-06

- Run #5164 / Run ID 47594546156 ran exact HEAD bfee641853b9387f8f059fd6ade1229c5b8efe4b. :app:testDebugUnitTest compiled and executed 517 tests: 502 passed, 15 failed. This is a real test execution, not a compile failure.
- Failures grouped from the JUnit XML/report artifact: missing Login UI v2 action bookType binding; facade tests not wiring live content readers; selector tests incorrectly treating selector content as a network URL; HTTP response tests invoking the one-argument source key/value get(key) overload instead of pinned get(url, headers); context-free Rhino scopes not defining book/chapter null values because Scriptable.NOT_FOUND was mistaken for null; Scriptable array/object result conversion occurring after the coroutine-bound Rhino Context exited; dynamic WebView header context not receiving book/chapter because of the same missing-property defect; stale expected bookType=0 despite bridge construction with bookType=1; raw basicScript assertion expecting escaped quote characters; and duplicate WebView Cookie header reconstruction beside the original scoped response cookie.
- Pinned Legado source at 330e606c4d57e08adc056ff8ab7a4132c784da9a confirms JsExtensions.get(url, headers) is the HTTP response API, AnalyzeRule.getString(rule, content, isUrl) selects from supplied/current content and resolves extracted URLs without fetching, and SourceLoginJsExtensions receives bookType.
- Repair task ID: R3-APP-UNIT-TEST-15FAIL-20261206-001. Scope: fix confirmed production context/result/login/cookie defects and align tests with pinned API semantics; do not weaken or skip assertions.
- Production corrections: bind absent book/chapter/title as explicit null when Rhino returns Scriptable.NOT_FOUND; enter a Rhino Context while converting bounded Scriptable return values; pass the same typed bookType binding to Login UI v2 action scripts; deduplicate a WebView CookieManager snapshot copy when the same name/value is already represented by its scoped response Cookie.
- Test corrections: supply content/baseUrl callbacks in facade fixtures; verify selector URL resolution without misclassifying content as an HTTP request; use java.get(url, headers) for HTTP and java.get(key) for source storage; test getString three-argument URL resolution against selected links; correct bookType and raw-script assertions.
- Bixiange TOC JS test failed with "No Context associated with current Thread" while converting a returned JS array. The bounded Scriptable result projection now re-enters a Rhino Context; this repair still requires exact-HEAD CI verification.
- #5164 passed upstream pin checks, runtime contracts, model contracts, dependency/API inventories, Rhino/RuleAnalyzer classpath checks, G2d stage-1 probe, API 28 and API 35 instrumentation, Debug APK assembly and DEX checks. Those successes do not override the 15 App unit-test failures.
- Large in-app real-source E2E steps were skipped. No broad source-corpus acceptance is claimed. Runtime compatibility remains IN PROGRESS / NOT ACCEPTED.

- CookieJar follow-up review before #5165 test execution: the response-cookie delta can be present in both `currentWebViewCookies` and the merged `sourceHeader`. The duplicate filter now excludes matching response name/value pairs from both synthetic sources while retaining the original scoped response Cookie. This is included in the next exact-HEAD run; #5165 is superseded and must not be used as validation evidence.

- Final WebView AnalyzeRule context audit before the next validation run found the same Rhino `Scriptable.NOT_FOUND` distinction also affected absent `chapters`, `nextChapterUrl`, `fromBookInfo`, and `rssArticle` bindings. Those defaults now explicitly initialize for absent properties, and the context-free regression assertion covers all six default object/flag bindings.


## CI #5167 result and three-test follow-up registration — 2026-12-06

- Run #5167 / Run ID 47596973686 used exact HEAD `8a340c69a577a38c66593f8f0cea2ff3d045de4a`. Pinned upstream, contract tests, model contracts, JS API/dependency inventories, Rhino/RuleAnalyzer classpath, G2d probe, API 28 and API 35 instrumentation, JVM bridge ABI, Debug APK assembly and DEX class-definition verification passed.
- `:app:testDebugUnitTest` compiled and executed 517 tests: 514 passed, 3 failed. JUnit XML and Gradle retry diagnostics were downloaded and inspected. Failures:
  1. `RhinoSafeSourceJavaExtensionsCompatTest.analyzeRuleFacadePreservesSelectorAndMutationMethodsAcrossChaining`: test fixture generated an invalid URL by appending HTML markup to the selected href; URL resolver correctly rejected it.
  2. `RhinoSourceScriptRuntimeTest.webViewExecutorUsesEvaluatedDynamicSourceHeaders`: evaluated source-header JS produced no headers when it referenced the active Book/Chapter context; the dynamic header child scope needs an explicit, tested context projection.
  3. `SourceBrowserJavascriptBridgeTest.webViewRunScopeExposesOnlySafeScalarRuleContext`: assertion expected `typeof book/chapter === "undefined"`, but the production contract intentionally binds explicit null, whose JavaScript typeof is `"object"`; test must assert both typeof and strict-null semantics.
- Retry classifier correctly classified this as a non-retryable Gradle test failure; it was not a transient Maven 429.
- **Repair task registered:** `R3-APP-UNIT-TEST-3FAIL-20261206-001`. Starting HEAD `8a340c69a577a38c66593f8f0cea2ff3d045de4a`; pinned upstream remains `330e606c4d57e08adc056ff8ab7a4132c784da9a`. Allowed files: `app/src/main/java/app/badcat/client/runtime/RhinoSourceScriptRuntime.kt`, `app/src/test/kotlin/app/badcat/client/runtime/RhinoSafeSourceJavaExtensionsCompatTest.kt`, `app/src/test/kotlin/app/badcat/client/runtime/RhinoSourceScriptRuntimeTest.kt`, `app/src/test/kotlin/app/badcat/client/runtime/SourceBrowserJavascriptBridgeTest.kt`, this validation record and `03-LEGADO-RUNTIME-OVERVIEW.md`. No TLS policy, UI/product, persistence, unrelated runtime APIs or workflow changes.
- Acceptance: preserve the source-header rule's access to the active AnalyzeRule context and verify real Book/Chapter properties in the WebView request; keep invalid extracted URLs rejected and correct the fixture to return a valid URL; assert explicit null Book/Chapter semantics without weakening the contract; run focused tests and then the comprehensive workflow on a new exact HEAD. No test skipping or broad exception swallowing.
- Live source steps #5167 were skipped; no imported-source E2E campaign was executed. APK is diagnostic only. Compatibility remains IN PROGRESS / NOT ACCEPTED.


## App 单元测试全量重跑登记 — 2026-12-06

- Task ID: R5-APP-UNIT-TEST-FULL-RERUN-20261206-001.
- Starting HEAD: `39412f3772344628d1ebe01c43c740e79a6ab400`; branch: `integration/legado-upstream-runtime`.
- Scope: rerun the complete App JVM unit-test task only: `:app:testDebugUnitTest`. The dedicated workflow restores the exact pinned Legado Rhino fork JAR and verifies its SHA-256 before running Gradle.
- Exclusions: no WebView instrumentation, integration/contract suites, APK/DEX build, device validation, HTTP probes, or real-source E2E. This preserves the current App-unit-only validation scope.
- Trigger: this registration commit uses `[app-unit-only]` so the dedicated App-only workflow runs on the resulting exact HEAD; the broad Android workflow's assemble job is skipped by its existing commit-message guard.
- Acceptance: inspect the new run's exact HEAD, terminal workflow/job status, and all JUnit XML; report tests/failures/errors/skipped separately. The previous 543/543 result is not reused as this run's result.


## R6 — 完整兼容验证流程登记（2026-12-06）

- Task ID: `R6-COMPREHENSIVE-CI-VALIDATION-20261206-001`.
- Starting HEAD: `d6c1592847653d0f276947e36c2a1f136a1a077d`; branch: `integration/legado-upstream-runtime`; pinned Legado: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- User scope update: execute the complete applicable compatibility validation pipeline, not only `:app:testDebugUnitTest`.
- Included workflows on the integration branch: Android debug comprehensive workflow; App unit-only workflow; pinned upstream ABI/compile proof; pinned upstream chapter identity/ReadConfig contract; pinned upstream model/lifecycle contract; HtmlUnit SlotMap API 28 compatibility PoC; pinned upstream Room/model persistence contract.
- Trigger plan: push the task-registration commit without the `[app-unit-only]` guard so Android debug comprehensive validation is not skipped. Add path-scoped one-time push triggers to the two dispatch-only PoC workflows and touch the three path-filtered integration workflows; the trigger edits are workflow-only and do not alter test commands/assertions.
- Expected validation layers: integration-contract tests and fixed Rhino artifact verification; Legado runtime/model JVM tests; full App unit tests; third-category runtime unit tests; pinned ABI and API inventory/dependency closure; chapter identity/ReadConfig and model lifecycle contracts; API 28/API 35 WebView/bridge instrumentation; Debug APK assembly and RuleAnalyzer DEX verification; HtmlUnit SlotMap API compatibility probe; Room/model persistence instrumentation. Every step is reported by actual result, not by workflow green status alone.
- Source-smoke boundary: Android workflow's Nyasama endpoint probes and Python-based Bixiange/Pinshuzhai reading scripts are external network/HTML smoke tests. They are not Badcat in-app Legado Runtime E2E. Record their exact source and stage reached; never use them to claim full source compatibility.
- Exclusions on this branch: catalog lifecycle workflow is restricted to `catalog-lifecycle/026DH`; runtime variant proof to `runtime-proof/026BT`; storage PoC to `storage-poc/026CZ`. These isolated branch workflows are not silently retargeted to integration. `webview-rhino-focused-validation.yml` is not triggered because its first job cancels Android/Room/HtmlUnit validation runs and it repeats a narrower superseded validation scope. `cancel-duplicate-ci.yml` is housekeeping, not a product validation suite.
- Acceptance: each launched run must reach terminal state on the same exact resulting HEAD; inspect job/step statuses, logs, JUnit/XML and uploaded artifacts; separate pass/fail/skipped/blocked; identify infra/network failures without misclassifying them as product defects. Product compatibility and large-scale real in-app source E2E remain unaccepted unless directly evidenced.
- Status at registration: registered; no new full-pipeline run results yet. Previous App-only run 7 / Run ID `47600804163` on HEAD `d6c1592847653d0f276947e36c2a1f136a1a077d` completed 543/543 pass, but it does not satisfy this expanded scope.


## R7 — 单一总工作流整合验证（2026-12-06）

- Task ID: `R7-UNIFIED-COMPATIBILITY-WORKFLOW-20261206-001`。
- Starting HEAD: `664c6acf0b33920b3401b01aa2f75e3f6479b855`; branch: `integration/legado-upstream-runtime`; pinned Legado: `330e606c4d57e08adc056ff8ab7a4132c784da9`。
- User requirement: 所有适用验证必须合并到一个 GitHub Actions workflow run，不再由多个独立 push workflow 各自触发、分开统计。
- Implementation: 新增 `.github/workflows/comprehensive-compatibility.yml` 作为唯一 push/dispatch 入口；七个适用验证工作流改为 `workflow_call` reusable workflows，由总工作流作为七个 jobs 调用。所有 jobs 共享父级 run ID 和同一触发 SHA；aggregate job 检查全部 job 结果，任何失败/取消/跳过/缺失均使总 Run 失败。
- Included suites: Android debug comprehensive build/runtime validation; complete App JVM unit tests; pinned upstream ABI/compile; chapter identity/ReadConfig; model/lifecycle; HtmlUnit SlotMap API 28; Room/model persistence。
- Deduplication: Android workflow 本身已运行第三类 App Runtime unit profile，因此保留独立 App 全量 JVM 单测作为补充覆盖；不再单独触发这些子工作流。Android workflow 的旧 `[app-unit-only]` skip guard 移除，确保总流程每次都执行。子工作流的 concurrency 改为按父级 `run_id` 隔离，避免同一分支的后续总 Run 意外取消当前总 Run。
- Exclusions: `catalog-lifecycle/026DH`、`runtime-proof/026BT`、`storage-poc/026CZ` 仍是隔离分支 PoC，不挪到 integration；`cancel-duplicate-ci.yml` 是维护工作流，不作为兼容测试 job；旧 `webview-rhino-focused-validation.yml` 继续不调用，避免取消其他验证或重复窄范围测试。
- Existing split runs on starting SHA remain immutable historical evidence; they are not combined retroactively and do not satisfy the new single-run gate. At registration, HtmlUnit run `47601205609` was still running; all other R6 runs had reached terminal state. The earlier Android workflow run `47601204469` failed before registering any job (zero jobs), so it is not a Gradle/product test failure.
- Acceptance: new parent workflow must be triggered by the resulting integration HEAD; verify one parent run contains all seven reusable jobs plus aggregate, all jobs check out the same exact SHA and pinned Legado SHA, inspect job/step/JUnit/log/artifact evidence, and ensure the aggregate job fails if any suite is not successful. Do not count the previous split runs as unified-run evidence.
- Status at commit registration: implementation committed; unified workflow execution and its exact-SHA results pending.


## R8 — 大规模真实书源 Android Runtime 端到端验证补齐（2026-12-06）

- Task ID: `R3-PUBLIC-SOURCE-CAMPAIGN-20261206-001`.
- Starting HEAD: `67ddda0f8a8cf97ecce7f767c37d8ce6166d457f`; branch: `integration/legado-upstream-runtime`; pinned Legado: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- User clarified the unified pipeline must include the real in-app large-scale source campaign, not only WebView/RuleAnalyzer checks, App unit tests, contracts, dependency closure, Rhino checks, and APK/DEX verification.
- Gap at starting HEAD: API 28/API 35 emulator commands set `SKIP_PUBLIC_LEGADO_E2E=1` and invoke only `AndroidSourceWebViewHostInstrumentedTest`; the existing four-source public test was not run by the unified workflow and included four hosts the user had paused.
- Corpus: `app/src/androidTest/assets/legado-sources/public-source-campaign-20261206.json`, 80 distinct public source hosts from `liufuyou/read` `sources/yck-novel.json` at immutable commit `69a7c2300d5f8abbd47eaba21e8f80c36bd30279` (upstream blob `f7923ead448b27b9876aaa19692d6096032497f0`). Root license is CC BY-SA 4.0; attribution and selection rules are recorded in `docs/audits/legado-runtime-3.2f.47-public-source-campaign-provenance.md`.
- Preflight: active sources only; one source per distinct HTTP(S) host; complete search/detail/TOC/content rule groups; no executable `<js>`/`@js:`, dynamic-code or remote-script markers, embedded credentials/cookies, explicit adult source names, or the four paused hosts `xtangsanshu.com`, `00shu.la`, `bqg.fun`, `jhsssd.com`. Rule values are retained; JSON whitespace is normalized.
- Corpus coverage counts (overlap allowed): 60 GET, 20 POST; 1 XPath, 6 JSONPath, 46 regex; 15 search-pagination rules; 24 next-content rules.
- Implementation: add immutable corpus asset; replace the four-source API 35 test with a data-driven production-engine campaign; execute import and live search for every descriptor, then explore and page-2 search where configured, detail → TOC (including configured TOC pagination) → up to two chapter-content requests (including configured same-chapter next-page rules) for each source reaching those stages; emit sanitized per-source/per-stage report. API 28 remains WebView/CookieManager/RuleAnalyzer; API 35 runs WebView host plus the large source campaign in the same Android job and same parent run.
- Timeouts/classification: search 20s; detail/TOC/content 15s; report distinguishes HTTP status, TLS/network, source-rule/resource, unsupported API, missing runtime class, and unresolved stage timeout. No third-party JS is executed and no security preflight is bypassed.
- Acceptance: all 80 descriptors import; all 80 real search requests are attempted; pagination and explore are attempted when configured; zero security blocks; at least one real source completes search → detail → TOC → content; inspect source report, test XML, exact parent run/child job/step, and APK/DEX artifacts. A green workflow without the source report or a full-chain pass is not acceptance.
- Status at registration: REGISTERED; no source-campaign result is assumed.

- Workflow robustness follow-up: API 28 and API 35 emulator scripts now run provider probe, RuleAnalyzer result verification, and WebView instrumentation independently, record each exit code, and fail only after all applicable checks have been attempted. API 35 also runs the 80-source campaign even if an earlier WebView/RuleAnalyzer step fails, preserving its report for diagnosis.


## 2026-12-06 — 用户纠正：只从 Android Build 统一运行

- 用户要求：不要乱开分支；总的测试就在 build 里面跑。
- 入口调整：不创建任何新分支，继续使用 `integration/legado-upstream-runtime`。将唯一 push/dispatch 入口设为 `.github/workflows/android-build.yml`；删除 `.github/workflows/comprehensive-compatibility.yml`，不再产生独立 comprehensive workflow。
- 同一个 Android Build workflow run 汇总：Android Runtime（API 28/API 35）、80 条真实书源 App E2E、第三类 App Runtime 单测、完整 App JVM 单测、固定 Legado 模型/lifecycle、chapter/ReadConfig、ABI/compile、HtmlUnit SlotMap API 28、Room/model persistence、Debug APK 及 RuleAnalyzer DEX。
- 各 reusable validation job 作为 Android Build 的 jobs，仍可分别查看日志，但共享同一个 workflow Run ID 和触发 exact SHA；aggregate job 对所有 jobs 统一判定。旧 workflow/run 仅作为历史记录，不能转算新 HEAD 通过。
- 新入口运行状态：待本次提交触发；未运行前不声明通过。


## R9 — 真实书源 Explore 分类与安全预检纠正（2026-12-06）

- Task ID：R3-PUBLIC-SOURCE-CAMPAIGN-EXPLORE-PREFLIGHT-20261206-001；starting HEAD a8fcf047ffd513c11d79019016d19bcf9bb4f6a0；branch integration/legado-upstream-runtime；固定 Legado SHA 不变。
- 首轮统一 Run #5184 / Run ID 47632281448 全部 9 jobs success；API 28/35 WebView/RuleAnalyzer、Debug APK/DEX、App JVM 单测、第三类单测及其他集成验证均 success。API 35 source report 为 80 imported / 80 searched / 4 full-chain passes；48 search failures、10 empty search results、4 detail failures、14 TOC failures。此数据是诊断基线，不是完整兼容验收。
- Root cause 1：E2E 测试把 Legado exploreUrl 菜单整体作为请求 URL。固定上游 BookSource.exploreKinds() 会解析 JSON 数组或 title::url 文本菜单，筛选 type=url 的分类后才请求分类 URL。改用显式 Explore URL 入口，禁止空分类/菜单原文请求。
- Root cause 2：安全预检只匹配少量未转义 JSON 字段名，漏掉嵌套字符串内的 imei、androidId、openudid、api_key、api_secret、device_id、uid、_token 及 Header Cookie。扩展字段名、嵌套 JSON、URL 参数、请求体和 Header 扫描；含静态凭据/设备标识的源从执行语料中替换，不把“未检测到”误报为安全。
- Root cause 3：失败报告仅保留分类，缺少足够诊断信息。增加脱敏、限长的失败消息和错误码；不输出 URL 查询值、Cookie、令牌或凭据。
- 允许修改：PublicLegadoSourcesEndToEndInstrumentedTest.kt、public-source-campaign-20261206.json、validate-public-source-e2e-report.py、本任务对应 provenance/audit 文档和第三类清单。
- Acceptance：80 个不同安全主机全部导入并实际搜索；所有启用且有静态 URL 分类的 Explore 源实际请求首个有效分类；按配置执行搜索/目录/正文分页；securityBlocked=0；至少一个真实源完整通过 search→detail→TOC→content；报告中每个失败均有可追溯且脱敏的错误码/分类/耗时；所有测试统一在一个 Android Build Run 内执行并核对 exact SHA、所有 jobs、steps 与 artifacts。
- 超时处理遵循用户既定要求：书源超时按解析器/规则执行缺陷优先调查，不得未经证据归咎于外部站点。HTTP 状态码、TLS、DNS 仍单独记录。
- 当前状态：REGISTERED；不得将 #5184 的首轮 source report 视为本任务通过。



## R9 — ExploreKind category execution, source preflight and failure diagnostics

- Implemented on the existing branch `integration/legado-upstream-runtime`; no new branch or separate workflow was created.
- The API 35 source campaign now mirrors pinned `BookSource.exploreKinds()` semantics for static JSON arrays and legacy `title::url` lines. It calls the explicit URL engine entry point for the first enabled `type=url` category per source and records expected/attempted/pass/fail counts.
- Security preflight recursively checks JSON objects/arrays and nested JSON strings, plus URL query keys and header names. Static secrets, cookies, authorization values and device identifiers block execution; executable JS remains excluded.
- All failed source stages now include classification, error code, redacted diagnostic and elapsed time. Timeout diagnostics explicitly prioritize parser/rule investigation.
- Report validation enforces complete Explore category attempt coverage and complete sanitized failure diagnostics, in addition to the original 80 imports/searches, zero security blocks and at least one full-chain pass.
- Status: implementation committed; exact-HEAD tests and the large source campaign are pending the next unified Android Build. No compatibility acceptance is claimed.


- Corpus review also replaced `lnovel.tw` because its ExploreKind JSON has a trailing comma rejected by pinned Legado's `GSON.fromJsonArray`; the replacement is `www.xxsy.net`. The reviewed corpus remains exactly 80 distinct hosts.


- API 28/35 instrumentation evidence integrity follow-up: preserve RuleAnalyzer, WebView host and API 35 source-campaign XML separately within the same Android Build run. The RuleAnalyzer report now references its preserved XML rather than the mutable Gradle output path. Exact-HEAD verification pending.


- Artifact uploads now include the full per-API WebView evidence folders and the recursive API 35 source-campaign evidence folder, so preserved RuleAnalyzer/WebView Host/source instrumentation XML is retained with the same Android Build run.


- #5188 App JVM unit-test job did not execute tests: Maven Central returned HTTP 429 while resolving the exact Kotlin Parcelize/compiler plugin dependency. Added a narrowly scoped retry classifier for this plugin-coordinate/429 combination, shared by the full App JVM suite and Third-category suite. Unrelated 429s and assertion/compiler failures remain non-retryable; the next unified Build must rerun and report actual JUnit counts.


## R10 — 网络综合书源真实导入兼容验证（2026-12-06）

- Task ID: `R3-NETWORK-BOOKSOURCE-IMPORT-20261206-001`.
- Starting HEAD: `f7242f7277bf2779f47c34d4b5b50492e5d56ecd`; branch: `integration/legado-upstream-runtime`; pinned Legado: `330e606c4d57e08adc056ff8ab7a4132c784da9a`.
- User request: attempt importing varied public online comprehensive BookSource bundles and identify why import reports format errors, limits or generic failures.
- Confirmed starting-code constraints: network body max 5 MiB; local catalog total persisted JSON max 5 MiB; codec max 2,000 sources; import codec rejects duplicate `bookSourceUrl` values within one document; catalog wraps persistence/limit exceptions in a generic save error. `decodeImportDocument` recognizes `sourceUrls` manifests, but `FileBookSourceCatalog.importJson` calls `decode` with manifests disallowed and does not fetch nested URLs.
- Public test sets (metadata-only import; no third-party source JS or book-site requests):
  1. XIU2/Yuedu aggregate: 22 entries / about 163 KB, public mirrors listed by the liufuyou/read index; GPL-3.0.
  2. YCK novel aggregate: 267 entries, `liufuyou/read` immutable snapshot `69a7c2300d5f8abbd47eaba21e8f80c36bd30279`, CC BY-SA 4.0 attribution retained.
  3. Yiove novel aggregate: 714 entries, same immutable snapshot and license/attribution.
  4. Shidahuilang backup `good.json`: listed as about 16.1 MB / 2,973 entries; use only as an isolated parser/storage stress input after descriptor security scan. Never execute its scripts or request book-site URLs. The index warns that it contains many HTTP endpoints and originates from a repository whose predecessor was blocked.
  5. cjj200011222/legado-booksource `all.json`: curated aggregate/auto-updated subscription candidate; verify current response and descriptor shape at test time.
- Goal: exercise the actual app network-import path and catalog persistence using isolated instrumentation storage. Record each URL's fetch status, redirect chain, response bytes, JSON root shape, decoded count, duplicate IDs, invalid records, import result, persisted count, resulting catalog bytes, and exact failure category. Also run sequential imports into one empty isolated catalog to expose cumulative catalog-size/count failures and repeated-import behavior.
- Required failure classes: DNS/TLS/connect/read timeout; HTTP status; upstream OkHttp redirect behavior (including HTTPS-to-HTTP); oversized response; malformed UTF-8/JSON; unsupported manifest/root; source-count limit; duplicate identity; invalid field/rule; aggregate catalog size/count; persistence/AtomicFile; runtime-state cleanup. Do not collapse these into one generic “import failed”.
- Implementation boundary: extract the existing network fetch path into a testable production importer and route the current screen through it; match the pinned upstream OkHttp boundary: trust-all TLS and hostname verifier, followSslRedirects/followRedirects enabled, no URL-user-info rejection, OkHttp-managed redirect/retry behavior, and 15s/15s/60s/60s timeouts. Do not add stricter import-transport security checks. Keep host resource caps separately disclosed. Improve user-visible diagnostics without exposing secrets. Measure public bundle sizes/counts before selecting any raised limits; do not remove bounds blindly. Confirm pinned upstream duplicate-URL/DAO semantics before changing duplicate handling. Treat nested `sourceUrls` fetching as a separate gated subtask until recursion, redirect, cycle, duplicate and partial-failure semantics are verified against the pinned upstream.
- Allowed tracked files: `app/src/main/java/app/badcat/client/SourceCatalogActivity.kt`; new `app/src/main/java/app/badcat/client/BookSourceNetworkImporter.kt`; `app/src/main/java/app/badcat/client/FileBookSourceCatalog.kt`; `integration-contract/src/main/kotlin/app/badcat/engine/LegadoBookSourceCodec.kt`; focused importer/catalog/codec tests under `app/src/test/` and `integration-contract/src/test/`; new Android instrumentation test under `app/src/androidTest/kotlin/app/badcat/client/`; `.github/scripts/runtime-webview-emulator-suite.sh`; this validation checklist, the third-category overview and new audit note `docs/audits/task-r3-network-booksource-import-20261206-001.md`. No new branch, no original APK/data access, no UI redesign, no source execution and no independent transport-policy tightening beyond the pinned upstream.
- Acceptance: all selected public aggregate URLs are actually attempted by the production Android importer; each result has a sanitized evidence row; standalone and sequential imports clearly identify network vs parser vs identity vs count/size/storage causes; repeated imports are idempotent according to confirmed upstream semantics; any raised bounds are justified by measured largest reviewed corpus and stress-tested on Android; exact-HEAD GitHub Build runs and instrumentation reports are inspected. A fetch-only or codec-only test is not an app network-import pass.
- Initial status: REGISTERED / IN PROGRESS. No external URL import has yet been executed by the production Android importer in this task. The current 80-source E2E campaign is a separate rule-execution test and does not validate network aggregate import.


## R10 implementation snapshot — pending exact-HEAD validation

- Implemented the production HTTP(S) importer extraction, bounded gzip/deflate response decoding, 60-second read timeout, 32 MiB response/catalog bound, 5,000-source bound and explicit catalog limit diagnostics.
- Added focused importer unit tests and a live API 35 instrumentation campaign for XIU2, YCK, Yiove, Shidahuilang large bundle and cjj aggregate URLs. The test uses isolated instrumentation-package storage and metadata-only import; no source JS or book-site URLs are executed.
- Exact resulting HEAD and CI report are pending. The original 5 MiB / 2,000-source behavior remains the registered starting-state evidence, not the new acceptance result.


- **Build integration follow-up:** API 35's existing emulator suite now runs `NetworkBookSourceImportInstrumentedTest` after the public-source runtime campaign and preserves its instrumentation XML plus `BadcatBookSourceImport` logcat report under the already-uploaded `build/public-source-e2e-api35/**` artifact path. No separate workflow or branch is created.


## R10 prerequisite — repair pre-existing App compile blocker (2026-12-06)

- Task ID: R3-IMPORT-BUILD-PREREQ-20261206-001.
- Starting HEAD: 6d739cddd3a8df1e1944556d87534315c45617d0; same branch and pinned Legado SHA.
- Evidence: Run #5221 / Run ID 47652784231, third-category unit profile stopped before executing tests because BadcatSourceHttpGatewayFactory.kt passed LegadoResolvedUrl to the String-only url parameter at four call sites (lines 111, 135, 160, 185). This is a compile blocker in the previously edited dynamic-header bridge; no importer test executed in that attempt.
- Minimal correction: use the existing SourceRequestFactory.create(source, resolved: LegadoResolvedUrl, sourceHeaders) overload at those four call sites. Do not convert the resolved object to a plain URL string because that would discard method, headers, body, timeout, redirect, retry and charset options.
- Allowed files: app/src/main/java/app/badcat/client/runtime/BadcatSourceHttpGatewayFactory.kt; app/src/test/kotlin/app/badcat/client/runtime/BadcatSourceHttpGatewayFactoryTest.kt only if a focused regression is required; this validation checklist, the third-category overview and the R10 import audit.
- Acceptance: App Kotlin compilation succeeds; the third-category JVM suite executes and reports JUnit counts; then API 35 reaches the live network aggregate import test. This is a build prerequisite only, not a claim that dynamic headers or network imports have passed.


## R3 multi-format BookSource import compatibility — registration (2026-12-06)

- Task ID: `R3-SOURCE-IMPORT-FORMAT-COMPAT-20261206-002`; starting HEAD: `8052b53503eb8161cf7e9758017026e033ea6c2b`; branch remains `integration/legado-upstream-runtime`; pinned Legado SHA unchanged.
- Audit: `docs/audits/task-r3-source-import-format-compat-20261206-002.md`.
- Confirmed against pinned `ImportBookSourceViewModel.kt`, `BookSourceImport.kt`, `JsSourceConfig.kt`, and `GsonExtensions.kt`: import dispatch supports JSON object/array, absolute URL, URI/local text, and pure-JS source text; fetched/local text is content-sniffed; sourceUrls manifests fetch children sequentially; JS extraction executes top-level config code in the pinned Rhino scope and validates required functions; custom StringJsonDeserializer converts primitive/object/array field values to strings/compact JSON.
- Host gaps confirmed: catalog production path rejects sourceUrls manifests despite a parser branch; no JS-source extraction path; known string fields reject upstream-supported non-string JSON values; fetched network content is returned as text without format dispatch.
- Allowed files, security constraints, bounded manifest recursion, duplicate-ID investigation, test matrix and acceptance are defined in the audit note. No code changes or test results are claimed by this registration.
- Separate CI state at registration: branch HEAD `8052b53503eb8161cf7e9758017026e033ea6c2b`, Run #5222 / ID `47653481864` failed in the duplicate-cancellation guard because it could not confirm cancellation of superseded Run #5221 / ID `47652784231`; all substantive validation jobs were skipped. Run #5221 was still reported in progress at inspection time. Neither run validates the importer.


## 2026-12-06 prerequisite repair result — R3-IMPORT-BUILD-PREREQ-20261206-001

- Validation source snapshot: GitHub branch baseline `e5f5c348b01632314a489ff1446612f27497a29f`, with the single local working-copy patch to `BadcatSourceHttpGatewayFactory.kt`; the server directory is a codeload snapshot and has no Git HEAD metadata.
- Production compile: `:app:compileDebugKotlin` and `:app:compileDebugJavaWithJavac` passed after correcting all four resolved-header request call sites. The fix constructs the base request through the pinned `LegadoResolvedUrl` overload, then overlays explicit callback method/body/headers while retaining resolved timeout/redirect/retry/charset fields and applying the callback's transport policy.
- Focused App JVM run (excluding the Robolectric lifecycle class): 12 tests total, 11 passed, 1 failed. `BookSourceNetworkImporterTest` 6/6 passed; `FileBookSourceCatalogOrderTest` 1/1 passed; `SourceBookImportUriTest` 3/3 passed; `BadcatSourceHttpGatewayFactoryTest` 1/2 passed.
- The one failure is the dynamic source-header expectation in `javaAjaxInsideUrlRuleUsesDynamicSourceHeadersFromActiveRhinoScope`: expected `active-value`, received null. This path is outside the four compile-error call sites and is not counted as a BookSource import test failure; it remains a separately recorded runtime defect.
- `FileBookSourceCatalogLifecycleTest` was not completed on the server: Robolectric attempted to download its Android SDK artifact and stalled on the remote Maven transfer. The blocked Gradle invocation was stopped; no lifecycle result is claimed. Re-run this class in GitHub Actions.
- Earlier pinned codec contract run on the same source baseline: 21/21 passed. No APK was built and no GitHub Actions run has yet validated the patched revision.
- Status: compile blocker repaired locally; server focused validation partial; GitHub exact-HEAD validation pending. The multi-format import task remains IN PROGRESS and no importer feature is declared complete.


## R3 GitHub BookSource import validation workflow prerequisite — registration (2026-12-06)

- Task ID: `R3-IMPORT-GITHUB-RHINO-RESTORE-20261206-001`; starting HEAD: `edd5d6969e3c3360877d30b8b2d0db1203f9b7d7`; branch: `integration/legado-upstream-runtime`; fixed Legado SHA unchanged.
- Trigger evidence: CI #5223 / Run ID `47660868621` at exact HEAD `edd5d6969e3c3360877d30b8b2d0db1203f9b7d7`; the reusable App test job failed before tests because it restored upstream Rhino `5.3.0-legado.4` while `legado-rhino/build.gradle.kts` requires the API-28-safe fork `5.3.0-legado.4-badcat.1`. The correctly pinned build script `.github/scripts/restore-api28-safe-pinned-rhino.sh` already exists and is used by the main assemble job, but not by `app-unit-tests-only.yml`.
- Goal: make the existing reusable App validation job restore and verify the exact pinned API-28-safe Rhino artifact, then run only Badcat-owned BookSource import tests (codec contract, network importer, catalog lifecycle/order and URI import routing). Do not create a new workflow or broaden this into public-source campaigns or unrelated runtime suites.
- Allowed files: `.github/workflows/app-unit-tests-only.yml`; `.github/workflows/android-build.yml` (job display name only); `.github/scripts/run-third-category-unit-tests.sh` (add a focused import-only mode); `docs/required/03-LEGADO-VALIDATION-2026-12-06.md`; `docs/required/03-LEGADO-RUNTIME-OVERVIEW.md`.
- Dependencies: `legado-rhino/build.gradle.kts` exact coordinate; existing `.github/scripts/restore-api28-safe-pinned-rhino.sh` and its pinned source/patch identities; current R3 BookSource import task registration.
- Acceptance: reusable job builds/restores and verifies `5.3.0-legado.4-badcat.1`; focused task executes only `LegadoBookSourceCodecTest`, `BookSourceNetworkImporterTest`, `FileBookSourceCatalogLifecycleTest`, `FileBookSourceCatalogOrderTest`, and `SourceBookImportUriTest`; JUnit counts and artifact report are uploaded; exact-HEAD CI logs confirm tests actually ran.
- Exclusions: no production parser/runtime changes, no new workflow, no branch creation, no public-source execution, no WebView/reader/login/Cookie/whole compatibility tests, no original APK/data access.
- Status: REGISTERED / IN PROGRESS. No workflow or script changes are included in this registration commit.


---

## R11 — Badcat-owned BookSource import format compatibility (2026-12-06)

**Scope boundary:** only the Badcat-owned import/catalog paths are in scope. Do not expand this task into upstream full-suite, WebView, reader, login, or public-source crawl testing.

Required implementation and focused verification:
- JSON object/array plus pinned Gson StringJsonDeserializer behavior (primitive → string, null → null, object/array → compact JSON).
- Pinned DAO duplicate identity semantics (INSERT OR REPLACE; last occurrence wins when persisted).
- JSON, .txt, and .js local text content dispatch by content, not extension; network URL responses support JSON and JS.
- Direct pasted text may contain a top-level sourceUrls manifest; fetch sequentially, accept JSON/JS children, reject nested manifests, and enforce URL/source/aggregate-byte limits.
- Network #requestWithoutUA, pinned OkHttp redirect/TLS/hostname/user-info behavior (including HTTPS downgrade), default UA/headers, gzip/raw-deflate/Brotli/ZIP, unknown-encoding pass-through, UTF-8 replacement decoding, timeout and cancellation resource release. Any remaining response/catalog size caps are explicit host resource limits, not upstream parity.
- Fixed Legado Rhino JS extraction: config and legacy source, normal/file-source function requirements, mainJs, CryptoJS, explore/login normalization, maxBatchSize, and review function pairing.
- Import-only Rhino scope must not expose Java package reflection; evalSuspend must bind/restore the active coroutine context so timeouts actually stop infinite scripts.
- Catalog import must use the existing atomic persistence, revision publication, and runtime invalidation path.
- The focused CI script must run codec, network importer, import coordinator, JS extractor, URI import, the single source-runtime CryptoJS regression, catalog lifecycle, and catalog order tests. Its retry summary must be initialized before updates.

**Current evidence (server snapshot only):** 55 focused non-Robolectric tests passed. Robolectric catalog lifecycle/order tests remain pending on the server because the Android framework artifact download did not complete. The latest GitHub run before these changes passed 46 baseline tests only; it does not validate R11.

**Completion gate:** R11 remains in progress until the expanded book-source-only GitHub Actions job passes on the new commit and the duplicate-ID catalog lifecycle test is included in that run. Review capability registration is still a known model/runtime gap and must not be represented as supported parity.

## R11 exact-HEAD GitHub result — 2026-12-06

- Exact HEAD: `8a17477ec13d91cf3eefe79a2b7a0c1a31fa4565`; workflow #5225 / Run ID `47669570121`.
- Dedicated `BookSource import-focused tests` job ID `146145396858`: **success**.
- Artifact `booksource-import-tests` (ID `15996182019`) inspected: **72 tests, 0 failures, 0 errors, 0 skipped**.
- JUnit breakdown: codec 22; import coordinator 6; network importer 11; catalog lifecycle 16; catalog order 1; JS extractor 12; persistent source-runtime CryptoJS 1; URI import 3.
- Confirmed the exact lifecycle testcase `importUsesPinnedDaoReplaceSemanticsForDuplicateSourceIds` executed and passed; this closes the previously pending Robolectric duplicate-ID verification.
- R11 Badcat-owned BookSource import-focused acceptance is **PASS** on GitHub. Do not generalize this to full Legado compatibility.
- Parent Android workflow #5225 overall is **FAILURE** because independent broader jobs failed (third-category full App suite, API 28 CookieManager, API 35 WebView and SlotMap API 28 proof). These are outside R11 import-only scope.
- Review/reply capability registration remains a separate open runtime gap: pinned upstream stores review/reply capability in `JsSourceReview`; current Badcat validates function pairing but has no equivalent capability cache/consumer. Do not claim review feature parity.



## R3 full Android validation and Debug APK — registration (2026-12-07)

- Task: `R3-FULL-ANDROID-VALIDATION-APK-20261207-001`; audit: `docs/audits/task-r3-full-android-validation-apk-20261207-001.md`.
- Starting HEAD: `26bb1ce0a5f9ff23289271994913d5c13fc06675`; branch: `integration/legado-upstream-runtime`; pinned Legado SHA unchanged.
- Goal: run the existing complete `.github/workflows/android-build.yml` validation graph and package the Debug APK from the same exact HEAD. Scope includes existing App/unit/contract suites, pinned upstream model/ABI/chapter/Room tests, Rhino, API 28/35 emulator checks, WebView/CookieManager/RuleAnalyzer, SlotMap API 28, public-source E2E and APK/DEX checks.
- No production code changes are part of this validation task. Failures must be reported and repaired only under separately registered tasks.
- The previous #5225 run is historical evidence for SHA `8a17477ec13d91cf3eefe79a2b7a0c1a31fa4565`, not acceptance evidence for the current HEAD. Its import-focused job passed 72/72; the overall workflow failed in independent broader jobs.
- Acceptance requires all required jobs passing and the APK artifact inspected on the same exact HEAD. A failed full workflow cannot be called complete acceptance.
- Status: REGISTERED / IN PROGRESS.


## R3 full Android validation result — Run #5226 (2026-12-07)

- Task R3-FULL-ANDROID-VALIDATION-APK-20261207-001; exact branch HEAD 9c5c88746fd140dce9818922c5d08d6c203409b8; [Run #5226](https://github.com/xkszds/badcat-legado-client/actions/runs/47679416698); overall FAILURE / NOT ACCEPTED.
- Passed: BookSource focused tests; pinned chapter identity/ReadConfig contracts; pinned upstream model/lifecycle contracts; pinned upstream App compile/JVM ABI; Room/RuleData API35 persistence; APK assemble and DEX RuleAnalyzer class-definition check.
- Failed: 550 App unit tests had 2 dynamic-source-header assertions fail (RhinoSourceScriptRuntimeTest.kt:2975, BadcatSourceHttpGatewayFactoryTest.kt:54); API28/API35 combined Android runs each exposed NetworkBookSourceImportInstrumentedTest.attemptsPublicAggregateBundlesThroughProductionNetworkImporter failing with “No public aggregate descriptor bundle could be imported”; SlotMap POC gate rejected the patched API28 run because expected JUnit test names did not match the four actual 4/4-passing probe methods. Original SlotMap artifact's API28 VerifyError was reproduced; patched API35 and root unit proof were skipped, so patch acceptance remains inconclusive.
- Public-source campaign report: 54 explore attempts / 11 passes / 43 failures; 5 full E2E passes. Not a broad-source acceptance result.
- APK: artifact badcat-legado-debug, ID 16001590510, exact same run/SHA; 42,311,287-byte APK; SHA-256 ccd84e7a8431988d6f20f3fdc41a9f0970f79014b705dce97b80c9dab8c9aa5c; 16 DEX files; RuleAnalyzer class verification passed. Artifact ZIP digest ac88e9045f3a7ba914ecea0fa19e1fbe4d425482585f5dede4eacb00315ccbbf.
- No production code changed in this validation task. APK is a Debug test build only; full compatibility/release acceptance is blocked. Fix dynamic-header tests, production aggregate-import failures and SlotMap POC evidence gate, then rerun all gates on a new exact HEAD.


## R3 full validation result — Run #5242 (2026-12-07)

- Run #5242 / Run ID `47703186137`; exact tested SHA `e8f092e67c5a81c185a9d4e2f295fcd38a9fb93a`; [GitHub Actions run](https://github.com/xkszds/badcat-legado-client/actions/runs/47703186137). Overall workflow: SUCCESS.
- All seven validation jobs completed successfully; duplicate-run cancellation guard passed.
- App JVM suite: 574/574, 0 failures/errors/skips. Dedicated BookSource import artifact: 72/72, 0 failures/errors/skips (codec 22, catalog lifecycle 16, JS extractor 12, network importer 11, coordinator 6, URI import 3, catalog order 1, CryptoJS runtime 1).
- API28: WebView host 6/6; RuleAnalyzer 16/16; patched SlotMap 4/4. API35: WebView host 6/6; RuleAnalyzer 16/16; patched SlotMap 4/4. Original SlotMap dependency failures were reproduced as expected on both API levels; patched D8/minSdk28 and fork JVM concurrency/promotion tests passed.
- API35 production public-source campaign test suite: 10/10; network aggregate importer instrumentation: 1/1. The latter is API35 evidence only; do not infer API28 aggregate-import instrumentation.
- Public-source production-engine campaign: 80 descriptors imported and 80 searches attempted; 5 full search→detail→TOC→content passes; 54 configured Explore categories attempted, 11 passed / 43 failed. The current test only requires at least one full E2E pass. This is diagnostic evidence, not broad-source acceptance. It exposed unsupported AnalyzeUrl WebView/webJs options, CSS parse failures, hard-coded stage timeout instrumentation, and missing Explore rule configurations; external site failures must be separately classified.
- Pinshuzhai external Python endpoint smoke failed because the pinned descriptor URL returned HTTP 404. It is a non-blocking external endpoint probe, not an app-runtime E2E test.
- Debug APK artifact: 42,311,287 bytes; SHA-256 `b8bbd386adae95e251052777e9a02d3417aceeac10a90ce00eb931cc965ff5a5`; 16 DEX files; DEX proof confirms `io.legado.app.model.analyzeRule.RuleAnalyzer` is defined. Diagnostic artifact only; no user delivery.
- Original R3 blocker-repair scope (dynamic-header tests, production network importer, SlotMap evidence) is verified repaired. Overall Legado source compatibility remains IN PROGRESS / NOT ACCEPTED.

## R3 public-source runtime compatibility repair — registration (2026-12-07)

- Task ID: `R3-PUBLIC-SOURCE-RUNTIME-COMPAT-20261207-003`; audit: `docs/audits/task-r3-public-source-runtime-compat-20261207-003.md`.
- Starting HEAD: `bee1e3823ebebd1d636a1e21dba8746fb85d15a8`; branch `integration/legado-upstream-runtime`; pinned Legado SHA unchanged.
- Registration is based on the exact API35 80-source production-engine report from #5242, not on external Python parsing.
- Initial proven gap: `LegadoUrlResolver` rejects AnalyzeUrl `webView` / `webJs` even though the Android source WebView host is already created and injected into the Rhino runtime. Additional exact-source CSS parse failures use the wrapped signature `Legado CSS evaluation failed: Index: 1, Size: 1`.
- Campaign `STAGE_TIMEOUT` values are currently generated by the test harness's own 15s/20s `withTimeout`, while the source HTTP client default is 60s; phase-level HTTP/decode/parser/JS timing is required before attribution. User priority is to investigate parser/runtime execution, not to dismiss timeouts as network.
- Missing `ruleExplore.bookList` must be separated from actual missing runtime support; invalid/unconfigured source rules are not a parser capability failure. Pinshuzhai's external smoke descriptor URL is stale (HTTP 404) and must not be represented as app-runtime E2E.
- Allowed files, pinned-upstream investigation, typed WebView host handoff, CSS differential regression, stage timing, campaign accounting, and acceptance gates are defined in the audit note. No production implementation is accepted by this registration.
- Status: REGISTERED / INVESTIGATION AND REPAIR IN PROGRESS. APK delivery remains withheld.


## 2026-12-07 — BookSource import transport parity amendment

- User direction: network-import security and redirect behavior must match `LegadoTeam/legado@330e606c4d57e08adc056ff8ab7a4132c784da9a`; do not invent stricter TLS, hostname, HTTPS downgrade, URL-credential, or redirect-count restrictions.
- Pinned upstream behavior was rechecked directly in GitHub source: shared OkHttp trust-all X509 manager and always-true hostname verifier; `followRedirects(true)`, `followSslRedirects(true)`, `retryOnConnectionFailure(true)`; connect/write 15s, read/call 60s; UA marker removal; gzip/raw-deflate/Brotli; ZIP first-entry decoding; non-2xx response bodies passed to the import parser; default UTF-8 replacement decoding.
- The importer implementation is changed to a dedicated OkHttp client with those semantics. The 32 MiB decoded-body cap is retained only as a documented Badcat resource guard and remains a known difference from upstream.
- Added real MockWebServer tests for >5 redirects, HTTPS-to-HTTP, invalid certificate/hostname acceptance, URL user-info, 404 body parsing, UA/headers, no-UA marker, gzip/raw-deflate/Brotli/ZIP, unknown encoding, malformed UTF-8 replacement, cancellation and resource cap.
- Exact-HEAD GitHub validation is required before marking this amendment passed. No workflow YAML is changed; the existing Android Build is the validation entry.

## 2026-12-08 — 用户纠正：80 源总目标与 10 源批次不得混淆

- **总语料目标仍为 80 个不同书源主机**，见 R8 的固定 80-source corpus 与 R9 验收标准；这不是书源导入功能测试任务。
- 针对其中 10 个书源的后续 CI，是从既定 80 源计划中选取的限定 cohort/诊断批次。它的结论只覆盖这 10 个源和该 CI 实际执行的阶段；不能把 10 个替代 80，也不能把 10 个结果外推到其余 70 个。
- 每次记录都必须写明：80 源总分母、当前实际 cohort 数量、来源标识、具体执行阶段（search / explore / detail / TOC / content / pagination / login / Cookie 等，以报告为准）、逐源结果、未执行阶段和剩余样本。
- **严禁混淆两类任务：**
  - 书源运行兼容验证：验证 Legado runtime 对真实书源规则、请求与阅读链路的执行能力。
  - 书源导入验证：验证本地/网络文件或 URL 导入、格式识别、选择/去重、保存、重开和恢复。
  本次 10 源验证不能仅因涉及“书源”就改记为导入验证；除非 CI 的测试代码和报告明确执行导入流程，否则不得作此结论。
- CI 绿色只说明该 run 中实际执行的检查成功。80 条描述符被载入/导入或 80 个搜索请求被发起，不等于 80 条书源完整通过；必须依据逐源报告和登记的通过条件分别统计。
- **执行要求：** 后续继续原定 80 源验证顺序，不另起导入任务、不擅自更换验证目标、不跳过剩余 cohort。任何总目标或任务类别调整必须由用户明确提出。
- 本条是对本轮执行错误的纠正性流程规则，不改写历史 CI 结果，不宣称 80 源或 10 源之外的任何未执行范围通过。

